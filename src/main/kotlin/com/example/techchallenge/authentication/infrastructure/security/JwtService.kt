package com.example.techchallenge.authentication.infrastructure.security

import com.nimbusds.jose.jwk.source.ImmutableSecret
import com.example.techchallenge.authentication.application.AccessTokenIssuer
import com.example.techchallenge.authentication.application.Administrator
import com.example.techchallenge.authentication.application.IssuedAccessToken
import com.example.techchallenge.shared.domain.ClockProvider
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.BadJwtException
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.JwtException
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.UUID
import javax.crypto.spec.SecretKeySpec

@ConfigurationProperties("garage-flow.security.jwt")
data class JwtProperties(
    val issuer: String = "garage-flow",
    val secret: String = "",
    val accessTokenTtl: Duration = Duration.ofMinutes(15),
    val customerIssuer: String = "garage-flow-customer",
    val customerAudience: String = "garage-flow-api",
    val customerSecret: String = "",
)

class JwtService(
    private val properties: JwtProperties,
    private val clockProvider: ClockProvider,
) : AccessTokenIssuer {
    private val secretKey = SecretKeySpec(validatedSecret(properties.secret), "HmacSHA256")
    private val encoder: JwtEncoder = NimbusJwtEncoder(ImmutableSecret(secretKey))
    private val adminDecoder: JwtDecoder = nimbusDecoder(secretKey)
    private val customerDecoder: JwtDecoder? = properties.customerSecret
        .takeIf { it.isNotBlank() }
        ?.let { nimbusDecoder(SecretKeySpec(validatedSecret(it), "HmacSHA256")) }

    init {
        require(properties.issuer.isNotBlank()) { "JWT issuer must be configured" }
        require(properties.customerIssuer.isNotBlank()) { "Customer JWT issuer must be configured" }
        require(properties.customerAudience.isNotBlank()) { "Customer JWT audience must be configured" }
        require(!properties.accessTokenTtl.isZero && !properties.accessTokenTtl.isNegative) {
            "JWT access token TTL must be positive"
        }
    }

    override fun issue(administrator: Administrator): IssuedAccessToken {
        val issuedAt = clockProvider.now()
        val expiresAt = issuedAt.plus(properties.accessTokenTtl)
        val claims = JwtClaimsSet.builder()
            .issuer(properties.issuer)
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .subject(administrator.username)
            .claim("administratorId", administrator.id.value.toString())
            .claim("roles", administrator.roles.map { it.name }.sorted())
            .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).build()
        val token = encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
        return IssuedAccessToken(token, properties.accessTokenTtl.seconds)
    }

    fun decoder(): JwtDecoder = ValidatingJwtDecoder(
        adminDecoder = adminDecoder,
        customerDecoder = customerDecoder,
        adminIssuer = properties.issuer,
        customerIssuer = properties.customerIssuer,
        customerAudience = properties.customerAudience,
    )

    private fun nimbusDecoder(key: SecretKeySpec): JwtDecoder = NimbusJwtDecoder.withSecretKey(key)
        .macAlgorithm(MacAlgorithm.HS256)
        .build()

    private fun validatedSecret(secret: String): ByteArray = secret.toByteArray(StandardCharsets.UTF_8).also {
        require(it.size >= 32) { "JWT secret must contain at least 32 bytes" }
    }
}

private class ValidatingJwtDecoder(
    private val adminDecoder: JwtDecoder,
    private val customerDecoder: JwtDecoder?,
    private val adminIssuer: String,
    private val customerIssuer: String,
    private val customerAudience: String,
) : JwtDecoder {
    override fun decode(token: String): Jwt {
        decodeAdministrator(token)?.let { return it }
        decodeCustomer(token)?.let { return it }
        throw BadJwtException("Invalid token")
    }

    private fun decodeAdministrator(token: String): Jwt? = try {
        adminDecoder.decode(token).takeIf { jwt ->
            jwt.getClaimAsString("iss") == adminIssuer && jwt.getClaimAsStringList("roles")?.contains("ADMIN") == true
        }
    } catch (exception: JwtException) {
        null
    }

    private fun decodeCustomer(token: String): Jwt? {
        val decoder = customerDecoder ?: return null
        return try {
            decoder.decode(token).takeIf { jwt ->
                jwt.getClaimAsString("iss") == customerIssuer &&
                    jwt.audience.orEmpty().contains(customerAudience) &&
                    jwt.getClaimAsStringList("roles")?.contains("CUSTOMER") == true &&
                    runCatching { UUID.fromString(jwt.subject) }.isSuccess
            }
        } catch (exception: JwtException) {
            null
        }
    }
}
