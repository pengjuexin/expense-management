/**
 * 爱信诺开放平台报文加解密组件。
 * 支持对接文档中的加密类型：2（CA 标准加密，依赖 CA 动态库）、3（CA 通用加密）、5（SM2 加密）。
 */
package com.crown.expense.integration.invoice;

import com.crown.expense.common.ApiException;
import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.crypto.engines.SM2Engine;
import org.bouncycastle.crypto.params.ECDomainParameters;
import org.bouncycastle.crypto.params.ECPrivateKeyParameters;
import org.bouncycastle.crypto.params.ECPublicKeyParameters;
import org.bouncycastle.crypto.params.ParametersWithRandom;
import org.bouncycastle.jcajce.provider.asymmetric.ec.BCECPrivateKey;
import org.bouncycastle.jcajce.provider.asymmetric.ec.BCECPublicKey;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.jce.spec.ECParameterSpec;
import org.bouncycastle.jce.spec.ECPrivateKeySpec;
import org.bouncycastle.jce.spec.ECPublicKeySpec;
import org.bouncycastle.util.encoders.Hex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.security.Security;
import java.util.Base64;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

@Component
public class AisinoCryptoService {
    private static final Logger log = LoggerFactory.getLogger(AisinoCryptoService.class);
    private static final String SM2_CURVE = "sm2p256v1";

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private final String sm2PublicKey;
    private final String sm2PrivateKey;
    private final String caServerCertPath;
    private final String caClientPfxPath;
    private final String caClientPfxPassword;
    private final String caDllPath;

    private volatile Class<?> caApiClass;
    private volatile Class<?> caApiEncClass;

    public AisinoCryptoService(
            @Value("${app.invoice.verify.sm2-public-key:}") String sm2PublicKey,
            @Value("${app.invoice.verify.sm2-private-key:}") String sm2PrivateKey,
            @Value("${app.invoice.verify.ca-server-cert-path:}") String caServerCertPath,
            @Value("${app.invoice.verify.ca-client-pfx-path:}") String caClientPfxPath,
            @Value("${app.invoice.verify.ca-client-pfx-password:}") String caClientPfxPassword,
            @Value("${app.invoice.verify.ca-dll-path:}") String caDllPath) {
        this.sm2PublicKey = trim(sm2PublicKey);
        this.sm2PrivateKey = trim(sm2PrivateKey);
        this.caServerCertPath = trim(caServerCertPath);
        this.caClientPfxPath = trim(caClientPfxPath);
        this.caClientPfxPassword = caClientPfxPassword == null ? "" : caClientPfxPassword;
        this.caDllPath = trim(caDllPath);
    }

    /** 加密内层业务报文，返回外层 datagram 字符串。 */
    public String encrypt(String plaintext, String encryptCode, String zipCode) {
        return switch (normalizeCode(encryptCode)) {
            case "2" -> caDllEncrypt(plaintext, zipCode);
            case "3" -> caNoDllEncrypt(plaintext, zipCode);
            case "5" -> sm2Encrypt(plaintext, zipCode);
            default -> throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "不支持的发票查验加密类型：" + encryptCode + "（支持 2/3/5）");
        };
    }

    /** 解密外层响应 datagram，返回内层业务 JSON 字符串。 */
    public String decrypt(String ciphertext, String encryptCode, String zipCode) {
        return switch (normalizeCode(encryptCode)) {
            case "2" -> caDllDecrypt(ciphertext, zipCode);
            case "3" -> caNoDllDecrypt(ciphertext, zipCode);
            case "5" -> sm2Decrypt(ciphertext, zipCode);
            default -> throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "不支持的发票查验响应加密类型：" + encryptCode + "（支持 2/3/5）");
        };
    }

    // ==================== SM2（加密类型 5） ====================

    private String sm2Encrypt(String plaintext, String zipCode) {
        if (sm2PublicKey.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "发票查验 SM2 加密未配置：请设置 app.invoice.verify.sm2-public-key");
        }
        try {
            String data = isCompressed(zipCode) ? gzipBase64(plaintext) : plaintext;
            BCECPublicKey publicKey = convertHexToPublicKey(sm2PublicKey);
            ECParameterSpec parameters = publicKey.getParameters();
            ECPublicKeyParameters keyParameters = new ECPublicKeyParameters(publicKey.getQ(),
                    new ECDomainParameters(parameters.getCurve(), parameters.getG(), parameters.getN()));
            SM2Engine engine = new SM2Engine();
            engine.init(true, new ParametersWithRandom(keyParameters, new SecureRandom()));
            byte[] plainBytes = data.getBytes(StandardCharsets.UTF_8);
            byte[] cipherBytes = engine.processBlock(plainBytes, 0, plainBytes.length);
            return Hex.toHexString(cipherBytes);
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验 SM2 加密失败：" + exception.getMessage());
        }
    }

    private String sm2Decrypt(String ciphertext, String zipCode) {
        if (sm2PrivateKey.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "发票查验 SM2 解密未配置：请设置 app.invoice.verify.sm2-private-key");
        }
        try {
            BCECPrivateKey privateKey = convertHexToPrivateKey(sm2PrivateKey);
            ECParameterSpec parameters = privateKey.getParameters();
            ECPrivateKeyParameters keyParameters = new ECPrivateKeyParameters(privateKey.getD(),
                    new ECDomainParameters(parameters.getCurve(), parameters.getG(), parameters.getN()));
            SM2Engine engine = new SM2Engine();
            engine.init(false, keyParameters);
            byte[] cipherBytes = decodeCiphertext(ciphertext);
            byte[] plainBytes = engine.processBlock(cipherBytes, 0, cipherBytes.length);
            String data = new String(plainBytes, StandardCharsets.UTF_8);
            return isCompressed(zipCode) ? gunzipBase64(data) : data;
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验 SM2 解密失败：" + exception.getMessage());
        }
    }

    private BCECPublicKey convertHexToPublicKey(String publicKeyHex) {
        String value = publicKeyHex.trim();
        if (value.length() > 128) value = value.substring(value.length() - 128);
        String xCoord = value.substring(0, 64);
        String yCoord = value.substring(64);
        BigInteger x = new BigInteger(xCoord, 16);
        BigInteger y = new BigInteger(yCoord, 16);
        X9ECParameters x9 = GMNamedCurves.getByName(SM2_CURVE);
        ECParameterSpec domain = new ECParameterSpec(x9.getCurve(), x9.getG(), x9.getN());
        ECPublicKeySpec spec = new ECPublicKeySpec(x9.getCurve().createPoint(x, y), domain);
        return new BCECPublicKey("EC", spec, BouncyCastleProvider.CONFIGURATION);
    }

    private BCECPrivateKey convertHexToPrivateKey(String privateKeyHex) {
        BigInteger d = new BigInteger(privateKeyHex.trim(), 16);
        X9ECParameters x9 = GMNamedCurves.getByName(SM2_CURVE);
        ECParameterSpec domain = new ECParameterSpec(x9.getCurve(), x9.getG(), x9.getN());
        return new BCECPrivateKey("EC", new ECPrivateKeySpec(d, domain), BouncyCastleProvider.CONFIGURATION);
    }

    private byte[] decodeCiphertext(String ciphertext) {
        String value = ciphertext.trim();
        try {
            return Hex.decode(value);
        } catch (Exception ignored) {
            try {
                return Base64.getMimeDecoder().decode(value);
            } catch (Exception exception) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验响应密文格式不正确");
            }
        }
    }

    // ==================== CA（加密类型 2/3） ====================

    private String caDllEncrypt(String plaintext, String zipCode) {
        try {
            Class<?> api = caApiClass();
            Method method = api.getMethod("encrypt7sign7zip", String.class, byte[].class, String.class,
                    String.class, String.class, String.class);
            Object result = method.invoke(null, caServerCert(), caClientPfx(), caClientPfxPassword,
                    plaintext, zipCode, requireCaDllPath());
            return Base64.getEncoder().encodeToString((byte[]) result);
        } catch (ApiException exception) {
            throw exception;
        } catch (NoSuchMethodException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "CA 加解密组件版本不匹配：未找到 CaApi.encrypt7sign7zip");
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验 CA 加密失败：" + rootMessage(exception));
        }
    }

    private String caDllDecrypt(String ciphertext, String zipCode) {
        try {
            Class<?> api = caApiClass();
            Method method = api.getMethod("decrypt7check7zip", String.class, byte[].class, String.class,
                    byte[].class, String.class, String.class);
            Object result = method.invoke(null, caServerCert(), caClientPfx(), caClientPfxPassword,
                    Base64.getMimeDecoder().decode(ciphertext), zipCode, requireCaDllPath());
            return result == null ? "" : result.toString();
        } catch (ApiException exception) {
            throw exception;
        } catch (NoSuchMethodException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "CA 加解密组件版本不匹配：未找到 CaApi.decrypt7check7zip");
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验 CA 解密失败：" + rootMessage(exception));
        }
    }

    private String caNoDllEncrypt(String plaintext, String zipCode) {
        try {
            Class<?> api = caApiEncClass();
            Method method = api.getMethod("encrypt7sign", String.class, byte[].class, String.class, String.class);
            String data = isCompressed(zipCode) ? gzipBase64(plaintext) : plaintext;
            Object result = method.invoke(null, caPublicKey(), caClientPfx(), caClientPfxPassword, data);
            return Base64.getEncoder().encodeToString((byte[]) result);
        } catch (ApiException exception) {
            throw exception;
        } catch (NoSuchMethodException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "CA 加解密组件版本不匹配：未找到 CaApiEnc.encrypt7sign");
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验 CA 加密失败：" + rootMessage(exception));
        }
    }

    private String caNoDllDecrypt(String ciphertext, String zipCode) {
        try {
            Class<?> api = caApiEncClass();
            Method method = api.getMethod("decrypt7check", String.class, byte[].class, String.class, byte[].class);
            Object result = method.invoke(null, caPublicKey(), caClientPfx(), caClientPfxPassword,
                    Base64.getMimeDecoder().decode(ciphertext));
            String data = result == null ? "" : result.toString();
            return isCompressed(zipCode) ? gunzipBase64(data) : data;
        } catch (ApiException exception) {
            throw exception;
        } catch (NoSuchMethodException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "CA 加解密组件版本不匹配：未找到 CaApiEnc.decrypt7check");
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验 CA 解密失败：" + rootMessage(exception));
        }
    }

    private Class<?> caApiClass() {
        if (caApiClass != null) return caApiClass;
        synchronized (this) {
            if (caApiClass != null) return caApiClass;
            try {
                caApiClass = Class.forName("com.aisino.ca.CaApi");
                return caApiClass;
            } catch (ClassNotFoundException exception) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "未引入爱信诺 CA 加解密组件 ca.api（请将厂商 JAR 放入 backend/libs）");
            }
        }
    }

    private Class<?> caApiEncClass() {
        if (caApiEncClass != null) return caApiEncClass;
        synchronized (this) {
            if (caApiEncClass != null) return caApiEncClass;
            try {
                caApiEncClass = Class.forName("com.aisino.ca.CaApiEnc");
                return caApiEncClass;
            } catch (ClassNotFoundException exception) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "未引入爱信诺 CA 加解密组件 aisinoEnc（请将厂商 JAR 放入 backend/libs）");
            }
        }
    }

    private String caServerCert() {
        if (caServerCertPath.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "发票查验 CA 加密未配置：请设置 app.invoice.verify.ca-server-cert-path");
        }
        return readText(caServerCertPath, "服务端公钥证书");
    }

    /** CA 通用加密（类型 3）使用去除 PEM 头尾的证书公钥。 */
    private String caPublicKey() {
        return caServerCert()
                .replace("-----BEGIN CERTIFICATE-----", "")
                .replace("-----END CERTIFICATE-----", "")
                .replace("\r", "")
                .replace("\n", "")
                .trim();
    }

    private byte[] caClientPfx() {
        if (caClientPfxPath.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "发票查验 CA 加密未配置：请设置 app.invoice.verify.ca-client-pfx-path");
        }
        return readBytes(caClientPfxPath, "客户端私钥证书");
    }

    private String requireCaDllPath() {
        if (caDllPath.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "发票查验 CA 标准加密未配置：请设置 app.invoice.verify.ca-dll-path");
        }
        return caDllPath;
    }

    private String readText(String path, String label) {
        return new String(readBytes(path, label), StandardCharsets.UTF_8);
    }

    private byte[] readBytes(String path, String label) {
        try {
            return Files.readAllBytes(Path.of(path));
        } catch (Exception exception) {
            log.warn("读取发票查验{}失败 path={}", label, path, exception);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "无法读取发票查验" + label + "：" + path);
        }
    }

    // ==================== GZip / 工具方法 ====================

    private String gzipBase64(String plaintext) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            try (GZIPOutputStream gzip = new GZIPOutputStream(output)) {
                gzip.write(plaintext.getBytes(StandardCharsets.UTF_8));
            }
            return Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "发票查验报文压缩失败：" + exception.getMessage());
        }
    }

    private String gunzipBase64(String compressed) {
        try {
            byte[] bytes = Base64.getMimeDecoder().decode(compressed);
            try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(bytes));
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[1024];
                int offset;
                while ((offset = gzip.read(buffer)) != -1) output.write(buffer, 0, offset);
                return output.toString(StandardCharsets.UTF_8);
            }
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "发票查验报文解压缩失败：" + exception.getMessage());
        }
    }

    private boolean isCompressed(String zipCode) { return "2".equals(zipCode); }

    private String normalizeCode(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private String trim(String value) { return value == null ? "" : value.trim(); }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }
}
