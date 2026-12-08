/**
 * 爱信诺开放平台发票查验适配器。
 * 按开放平台对接流程实现：获取身份访问令牌 → 内层业务报文加密 → 外层公共参数签名 → 调用网关 → 解密响应。
 * 涉及接口：发票查验、批量发票查验申请、批量发票结果查询。
 */
package com.crown.expense.integration.invoice;

import com.crown.expense.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
@ConditionalOnProperty(prefix = "app.invoice.verify", name = "mock", havingValue = "false", matchIfMissing = true)
public class AisinoInvoiceVerifyGateway implements InvoiceVerifyGateway {
    private static final Logger log = LoggerFactory.getLogger(AisinoInvoiceVerifyGateway.class);
    /** 开放平台接口编码，来自产品文档。 */
    private static final String SINGLE_VERIFY_CODE = "51ys.jx.verify.web.query";
    private static final String BATCH_APPLY_CODE = "51ys.jx.invveri.web.batchapply";
    private static final String BATCH_RESULT_CODE = "51ys.jx.invveri.web.queryresult";
    private static final DateTimeFormatter TOKEN_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId BEIJING = ZoneId.of("Asia/Shanghai");
    private static final Set<String> SUCCESS_CODES = Set.of("0", "0000", "0001", "1000", "200", "SUCCESS", "success");
    private static final List<String> FAILURE_WORDS = List.of(
            "不一致", "不符", "失败", "查无", "不存在", "异常", "错误", "未通过", "作废", "红冲", "超过", "无此票", "无效");
    private static final List<String> SUCCESS_WORDS = List.of("一致", "通过", "成功", "正常", "有效");

    private final ObjectMapper mapper;
    private final AisinoCryptoService crypto;
    private final HttpClient http;
    private final String gatewayUrl;
    private final String tokenUrl;
    private final String userName;
    private final String taxpayerId;
    private final String terminalId;
    private final String authorizationCode;
    private final String registrationCode;
    private final String signType;
    private final String callType;
    private final String encryptCode;
    private final String zipCode;
    private final long pollIntervalMs;
    private final long pollTimeoutMs;

    private volatile String accessToken;
    private volatile long tokenExpiresAt;

    public AisinoInvoiceVerifyGateway(
            ObjectMapper mapper,
            AisinoCryptoService crypto,
            @Value("${app.invoice.verify.base-url:https://digi.51fapiao.cn}") String baseUrl,
            @Value("${app.invoice.verify.gateway-url:}") String gatewayUrl,
            @Value("${app.invoice.verify.user-name:}") String userName,
            @Value("${app.invoice.verify.taxpayer-id:}") String taxpayerId,
            @Value("${app.invoice.verify.terminal-id:0}") String terminalId,
            @Value("${app.invoice.verify.authorization-code:}") String authorizationCode,
            @Value("${app.invoice.verify.registration-code:}") String registrationCode,
            @Value("${app.invoice.verify.token-url:}") String tokenUrl,
            @Value("${app.invoice.verify.sign-type:HMacSHA256}") String signType,
            @Value("${app.invoice.verify.call-type:1}") String callType,
            @Value("${app.invoice.verify.encrypt-code:5}") String encryptCode,
            @Value("${app.invoice.verify.zip-code:2}") String zipCode,
            @Value("${app.invoice.verify.poll-interval-ms:1000}") long pollIntervalMs,
            @Value("${app.invoice.verify.poll-timeout-ms:20000}") long pollTimeoutMs) {
        this.mapper = mapper;
        this.crypto = crypto;
        String base = trimTrailingSlash(baseUrl);
        this.gatewayUrl = gatewayUrl == null || gatewayUrl.isBlank()
                ? base + "/api/v3.0/ele/purchase/verify" : gatewayUrl.trim();
        this.tokenUrl = tokenUrl == null || tokenUrl.isBlank()
                ? base + "/accessToken/v1.0/get" : tokenUrl.trim();
        this.userName = safe(userName);
        this.taxpayerId = safe(taxpayerId);
        this.terminalId = safe(terminalId).isBlank() ? "0" : safe(terminalId);
        this.authorizationCode = safe(authorizationCode);
        this.registrationCode = safe(registrationCode);
        this.signType = safe(signType).isBlank() ? "HMacSHA256" : safe(signType);
        this.callType = safe(callType).isBlank() ? "1" : safe(callType);
        this.encryptCode = safe(encryptCode).isBlank() ? "5" : safe(encryptCode);
        this.zipCode = "0".equals(safe(zipCode)) ? "0" : "2";
        this.pollIntervalMs = Math.max(200, pollIntervalMs);
        this.pollTimeoutMs = Math.max(1000, pollTimeoutMs);
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public List<Outcome> verify(List<InvoiceQuery> invoices) {
        requireConfigured();
        if (invoices == null || invoices.isEmpty()) return List.of();
        if (invoices.size() == 1) {
            log.info("发票查验：单张校验 invoiceNo={}", invoices.get(0).invoiceNo());
            return List.of(singleVerify(invoices.get(0)));
        }
        log.info("发票查验：批量校验 count={}", invoices.size());
        List<Outcome> batch = batchVerify(invoices);
        if (batch != null) return batch;
        List<Outcome> outcomes = new ArrayList<>(invoices.size());
        for (InvoiceQuery invoice : invoices) outcomes.add(singleVerify(invoice));
        return outcomes;
    }

    /** 单张发票查验：interfaceCode=51ys.jx.verify.web.query */
    private Outcome singleVerify(InvoiceQuery query) {
        JsonNode response = postEnvelope(SINGLE_VERIFY_CODE, queryNode(query));
        JsonNode invoiceList = parseInvoiceList(response.path("invoiceList"));
        if (invoiceList != null && invoiceList.isEmpty()) {
            String message = text(response, "cyjg", "resultTip", "msg", "message");
            return new Outcome(false, message.isBlank() ? "未获取到发票查验结果" : message);
        }
        JsonNode invoice = firstInvoice(response);
        return outcomeFromInvoice(invoice == null ? response : invoice);
    }

    /**
     * 批量查验：先调用批量申请接口拿到批次号，再轮询批量结果查询接口。
     * 返回 null 表示批量链路不可用，由调用方回退为逐张查验。
     */
    private List<Outcome> batchVerify(List<InvoiceQuery> invoices) {
        ObjectNode request = mapper.createObjectNode();
        ArrayNode list = request.putArray("invoiceList");
        for (InvoiceQuery invoice : invoices) list.add(queryNode(invoice));
        JsonNode applied;
        try {
            applied = postEnvelope(BATCH_APPLY_CODE, request);
        } catch (RuntimeException exception) {
            log.warn("批量发票查验申请失败，回退为逐张查验: {}", exception.getMessage());
            return null;
        }
        String batchNo = text(applied, "batchNo");
        if (batchNo.isBlank()) {
            log.warn("批量发票查验申请未返回批次号: {}", applied);
            return null;
        }
        long deadline = System.currentTimeMillis() + pollTimeoutMs;
        JsonNode result = null;
        while (System.currentTimeMillis() <= deadline) {
            sleep(pollIntervalMs);
            try {
                ObjectNode query = mapper.createObjectNode().put("batchNo", batchNo);
                result = postEnvelope(BATCH_RESULT_CODE, query);
            } catch (RuntimeException exception) {
                log.warn("批量发票查验结果查询失败，回退为逐张查验: {}", exception.getMessage());
                return null;
            }
            JsonNode invoiceList = parseInvoiceList(result.path("invoiceList"));
            int total = intValue(result, "totalNum");
            int complete = intValue(result, "completeNum");
            if (total > 0 && complete >= total) break;
            if (invoiceList != null && !invoiceList.isEmpty()) break;
        }
        if (result == null) return null;
        JsonNode invoiceList = parseInvoiceList(result.path("invoiceList"));
        if (invoiceList == null || invoiceList.isEmpty()) {
            log.warn("批量发票查验未返回结果，回退为逐张查验 batchNo={}", batchNo);
            return null;
        }
        Map<String, Outcome> outcomes = new HashMap<>();
        for (JsonNode item : invoiceList) {
            String invoiceNo = invoiceNoOf(item);
            if (invoiceNo.isBlank()) continue;
            outcomes.put(normalizeInvoiceNo(invoiceNo), outcomeFromInvoice(item));
        }
        List<Outcome> results = new ArrayList<>(invoices.size());
        for (InvoiceQuery invoice : invoices) {
            Outcome outcome = outcomes.get(normalizeInvoiceNo(invoice.invoiceNo()));
            results.add(outcome == null ? singleVerify(invoice) : outcome);
        }
        return results;
    }

    private ObjectNode queryNode(InvoiceQuery query) {
        ObjectNode node = mapper.createObjectNode();
        node.put("fpdm", query.invoiceCode());
        node.put("fphm", query.invoiceNo());
        node.put("kprq", compactDate(query.invoiceDate()));
        node.put("je", query.amount());
        if (query.checkCode() != null && !query.checkCode().isBlank()) node.put("jym", query.checkCode());
        return node;
    }

    /**
     * 构造开放平台外层报文并调用网关：
     * interfaceCode + zipCode + encryptCode + access_token + datagram + signtype 拼接后 HMacSHA256 签名。
     */
    private JsonNode postEnvelope(String interfaceCode, JsonNode innerBody) {
        String plaintext = write(innerBody);
        String zip = effectiveZipCode(plaintext);
        String datagram = crypto.encrypt(plaintext, encryptCode, zip);
        String token = accessToken();
        String signSource = interfaceCode + zip + encryptCode + token + datagram + signType;
        String signature = hmacHex(signSource, registrationCode);

        ObjectNode request = mapper.createObjectNode();
        request.put("interfaceCode", interfaceCode);
        request.put("zipCode", zip);
        request.put("encryptCode", encryptCode);
        request.put("access_token", token);
        request.put("datagram", datagram);
        request.put("signtype", signType);
        request.put("signature", signature);
        request.put("callType", callType);

        JsonNode response = postDirect(gatewayUrl, request);
        String code = text(response, "code");
        if (!isSuccessCode(code)) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "发票查验网关返回错误：" + text(response, "msg", "message", "code"));
        }
        String refreshedToken = text(response, "access_token");
        if (!refreshedToken.isBlank() && !refreshedToken.equals(accessToken)) {
            accessToken = refreshedToken;
        }
        String responseDatagram = text(response, "datagram");
        if (responseDatagram.isBlank()) {
            log.warn("发票查验网关响应未返回 datagram，按明文响应处理 interfaceCode={}", interfaceCode);
            return response;
        }
        String responseZip = orDefault(text(response, "zipCode"), zip);
        String responseEncrypt = orDefault(text(response, "encryptCode"), encryptCode);
        String decrypted = crypto.decrypt(responseDatagram, responseEncrypt, responseZip);
        try {
            return mapper.readTree(decrypted);
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验网关响应报文无法解析：" + exception.getMessage());
        }
    }

    private JsonNode postDirect(String url, JsonNode body) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(write(body), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "发票查验服务返回 HTTP " + response.statusCode() + "：" + abbreviate(response.body()));
            }
            return mapper.readTree(response.body());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验服务调用被中断");
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验服务调用失败：" + exception.getMessage());
        }
    }

    /**
     * 获取身份访问令牌：
     * 签名串 userName+taxpayerId+terminalId+signtype+authorizationCode+timestamp，
     * 使用调用方注册码作为 HMacSHA256 密钥，结果大写。
     */
    private String accessToken() {
        long now = System.currentTimeMillis();
        if (accessToken != null && now < tokenExpiresAt) return accessToken;
        synchronized (this) {
            if (accessToken != null && System.currentTimeMillis() < tokenExpiresAt) return accessToken;
            String timestamp = ZonedDateTime.now(BEIJING).format(TOKEN_TIMESTAMP);
            String source = userName + taxpayerId + terminalId + signType + authorizationCode + timestamp;
            String signature = hmacHex(source, registrationCode);
            ObjectNode request = mapper.createObjectNode();
            request.put("userName", userName);
            request.put("taxpayerId", taxpayerId);
            request.put("terminalId", terminalId);
            request.put("authorizationCode", authorizationCode);
            request.put("timestamp", timestamp);
            request.put("signtype", signType);
            request.put("signature", signature);
            JsonNode response = postDirect(tokenUrl, request);
            String code = text(response, "code");
            if (!code.isBlank() && !"1000".equals(code)) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "获取发票查验身份令牌失败：" + text(response, "msg", "message", "code"));
            }
            String token = text(response, "access_token");
            if (token.isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "获取发票查验身份令牌失败：" + text(response, "msg", "message", "empty access_token"));
            }
            long expiresIn = intValue(response, "expires_in");
            if (expiresIn <= 0) expiresIn = 7200;
            accessToken = token;
            tokenExpiresAt = System.currentTimeMillis() + Math.max(60, expiresIn - 60) * 1000L;
            log.info("获取发票查验身份令牌成功，有效期 {} 秒", expiresIn);
            return token;
        }
    }

    private void requireConfigured() {
        if (userName.isBlank() || taxpayerId.isBlank() || authorizationCode.isBlank() || registrationCode.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "发票查验服务尚未配置：请设置 app.invoice.verify.user-name、taxpayer-id、authorization-code、registration-code，或在本地启用 app.invoice.verify.mock=true");
        }
    }

    private String effectiveZipCode(String plaintext) {
        // 对接文档要求数据包大于 10k 时自动压缩。
        if (plaintext.getBytes(StandardCharsets.UTF_8).length > 10 * 1024) return "2";
        return zipCode;
    }

    private String hmacHex(String source, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(source.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte value : digest) result.append(String.format("%02X", value));
            return result.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("发票查验签名计算失败", exception);
        }
    }

    /** 从单张查验响应中解析查验结论。 */
    private Outcome outcomeFromInvoice(JsonNode input) {
        JsonNode node = unwrap(input);
        String resultMark = text(node, "cyjgbs");
        if (!resultMark.isBlank()) {
            boolean passed = "0001".equals(resultMark) || "0000".equals(resultMark);
            String description = text(node, "cyjg");
            return new Outcome(passed, description.isBlank()
                    ? (passed ? "查验一致" : "查验结果标识：" + resultMark) : description);
        }
        String resultCode = text(node, "resultCode");
        if (!resultCode.isBlank()) {
            boolean passed = isSuccessCode(resultCode);
            String description = text(node, "resultTip", "msg", "message");
            return new Outcome(passed, description.isBlank()
                    ? (passed ? "查验通过" : "查验未通过（" + resultCode + "）") : description);
        }
        String code = text(node, "code");
        String codeMessage = text(node, "msg", "message", "resultTip");
        if (!code.isBlank() && !isSuccessCode(code)) {
            return new Outcome(false, codeMessage.isBlank() ? "查验失败（" + code + "）" : codeMessage);
        }
        String description = text(node, "cyjg", "resultTip", "msg", "message", "result", "status");
        if (!description.isBlank()) {
            if (containsAny(description, FAILURE_WORDS)) return new Outcome(false, description);
            if (containsAny(description, SUCCESS_WORDS)) return new Outcome(true, description);
        }
        if (!code.isBlank() && isSuccessCode(code)) {
            return new Outcome(true, codeMessage.isBlank() ? "查验通过" : codeMessage);
        }
        if (hasInvoiceIdentity(node)) return new Outcome(true, "查验通过");
        return new Outcome(false, description.isBlank() ? "未获取到有效查验结果" : description);
    }

    private JsonNode firstInvoice(JsonNode response) {
        if (response == null) return null;
        JsonNode list = parseInvoiceList(response.path("invoiceList"));
        if (list != null && !list.isEmpty()) return unwrap(list.get(0));
        return response.isObject() ? response : null;
    }

    private JsonNode parseInvoiceList(JsonNode value) {
        if (value == null || value.isNull() || value.isMissingNode()) return null;
        if (value.isArray()) return value;
        if (value.isObject()) {
            if (value.has("invoiceList")) return parseInvoiceList(value.get("invoiceList"));
            ArrayNode array = mapper.createArrayNode();
            array.add(value);
            return array;
        }
        if (value.isTextual()) {
            String text = value.asText("").trim();
            if (text.isBlank()) return null;
            try {
                return parseInvoiceList(mapper.readTree(text));
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private JsonNode unwrap(JsonNode node) {
        if (node != null && node.isObject() && node.has("invoiceInfo")) return node.path("invoiceInfo");
        return node;
    }

    private String invoiceNoOf(JsonNode item) {
        return text(unwrap(item), "fphm", "invoiceNo", "invoice_no");
    }

    private String write(JsonNode node) {
        try {
            return mapper.writeValueAsString(node);
        } catch (Exception exception) {
            throw new IllegalArgumentException("发票查验请求序列化失败", exception);
        }
    }

    private static String text(JsonNode node, String... fields) {
        if (node == null) return "";
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value != null && !value.isNull()) {
                String text = value.asText("").trim();
                if (!text.isBlank()) return text;
            }
        }
        return "";
    }

    private static int intValue(JsonNode node, String field) {
        if (node == null) return 0;
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return 0;
        try {
            return Integer.parseInt(value.asText("0").trim());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static boolean isSuccessCode(String code) {
        return SUCCESS_CODES.contains(code) || SUCCESS_CODES.contains(code.toUpperCase(Locale.ROOT));
    }

    private static boolean containsAny(String value, List<String> words) {
        for (String word : words) if (value.contains(word)) return true;
        return false;
    }

    private static boolean hasInvoiceIdentity(JsonNode node) {
        return node != null && node.isObject() && (node.has("fphm") || node.has("invoiceNo")
                || node.has("invoice_no") || node.has("fpdm") || node.has("invoiceCode"));
    }

    private static String compactDate(String value) {
        return value == null ? "" : value.replace("-", "").replace("/", "").replace(".", "");
    }

    private static String normalizeInvoiceNo(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private static String safe(String value) { return value == null ? "" : value.trim(); }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String trimTrailingSlash(String value) {
        String result = value == null ? "" : value.trim();
        while (result.endsWith("/")) result = result.substring(0, result.length() - 1);
        return result;
    }

    private static String abbreviate(String value) {
        if (value == null) return "";
        return value.length() <= 300 ? value : value.substring(0, 300) + "…";
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.BAD_GATEWAY, "批量发票查验等待被中断");
        }
    }
}
