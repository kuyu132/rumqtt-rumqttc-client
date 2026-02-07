package io.rumqtt.android

/**
 * TLS/SSL 连接配置
 * 
 * @param caCertPath CA 证书文件路径（assets 目录中的路径）
 * @param caCertData CA 证书内容（字节数组）
 * @param clientCertPath 客户端证书文件路径
 * @param clientCertData 客户端证书内容（字节数组）
 * @param clientKeyPath 客户端私钥文件路径
 * @param clientKeyData 客户端私钥内容（字节数组）
 * @param serverName 服务器名称（SNI）
 * @param verifyHostname 是否验证主机名
 */
data class TlsConfig(
    val caCertPath: String? = null,
    val caCertData: ByteArray? = null,
    val clientCertPath: String? = null,
    val clientCertData: ByteArray? = null,
    val clientKeyPath: String? = null,
    val clientKeyData: ByteArray? = null,
    val serverName: String? = null,
    val verifyHostname: Boolean = true
) {
    init {
        require(caCertPath != null || caCertData != null) {
            "Either caCertPath or caCertData must be provided"
        }
        if (clientCertPath != null || clientCertData != null) {
            require(clientKeyPath != null || clientKeyData != null) {
                "Client key must be provided when client certificate is provided"
            }
        }
    }
    
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as TlsConfig

        if (caCertPath != other.caCertPath) return false
        if (caCertData != null) {
            if (other.caCertData == null) return false
            if (!caCertData.contentEquals(other.caCertData)) return false
        } else if (other.caCertData != null) return false
        if (clientCertPath != other.clientCertPath) return false
        if (clientCertData != null) {
            if (other.clientCertData == null) return false
            if (!clientCertData.contentEquals(other.clientCertData)) return false
        } else if (other.clientCertData != null) return false
        if (clientKeyPath != other.clientKeyPath) return false
        if (clientKeyData != null) {
            if (other.clientKeyData == null) return false
            if (!clientKeyData.contentEquals(other.clientKeyData)) return false
        } else if (other.clientKeyData != null) return false
        if (serverName != other.serverName) return false
        if (verifyHostname != other.verifyHostname) return false

        return true
    }

    override fun hashCode(): Int {
        var result = caCertPath?.hashCode() ?: 0
        result = 31 * result + (caCertData?.contentHashCode() ?: 0)
        result = 31 * result + (clientCertPath?.hashCode() ?: 0)
        result = 31 * result + (clientCertData?.contentHashCode() ?: 0)
        result = 31 * result + (clientKeyPath?.hashCode() ?: 0)
        result = 31 * result + (clientKeyData?.contentHashCode() ?: 0)
        result = 31 * result + (serverName?.hashCode() ?: 0)
        result = 31 * result + verifyHostname.hashCode()
        return result
    }
}
