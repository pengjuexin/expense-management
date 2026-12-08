# 发票查验 CA 加解密厂商组件

爱信诺开放平台的 CA 加密类型（`encryptCode=2/3`）依赖厂商提供的 JAR，不随项目分发。接入时把厂商交付的 JAR 放入本目录，`build.gradle` 会通过 `fileTree(dir: 'libs', include: ['*.jar'])` 自动加载：

- `encryptCode=2`：CA 标准加密，需要 `ca.api-1.2.4.jar` 及对应平台的 CA 动态库，动态库路径通过 `INVOICE_VERIFY_CA_DLL_PATH` 配置。
- `encryptCode=3`：CA 通用加密，需要 `aisinoEnc-1.1.jar`（及 BouncyCastle，项目已内置）。

证书、私钥和密码通过以下环境变量配置：

```text
INVOICE_VERIFY_CA_SERVER_CERT_PATH=ca/网关证书.cer
INVOICE_VERIFY_CA_CLIENT_PFX_PATH=ca/AUTOTEST000000000000.pfx
INVOICE_VERIFY_CA_CLIENT_PFX_PASSWORD=******
INVOICE_VERIFY_CA_DLL_PATH=ca/xxxx.dll   # encryptCode=2 时必填
```

如果使用 `encryptCode=5`（SM2，默认），只需要配置 `INVOICE_VERIFY_SM2_PUBLIC_KEY` 和 `INVOICE_VERIFY_SM2_PRIVATE_KEY`，不依赖本目录。
