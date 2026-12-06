package com.example.techchallenge.shared.infrastructure.observability

import org.springframework.boot.json.JsonWriter
import org.springframework.boot.logging.structured.StructuredLoggingJsonMembersCustomizer
import org.springframework.core.env.Environment

/**
 * Customiza o JSON estruturado durante a inicialização do sistema de logging.
 *
 * Registrado pela propriedade `logging.structured.json.customizer` (e não como bean),
 * porque o logging é configurado antes da criação do ApplicationContext.
 */
class ObservabilityStructuredLoggingJsonCustomizer(
    private val environment: Environment,
) : StructuredLoggingJsonMembersCustomizer<Any> {
    override fun customize(members: JsonWriter.Members<Any>) {
        members.add("service", environment.getProperty("garage-flow.observability.service") ?: "garage-flow")
        members.add("env", environment.getProperty("garage-flow.observability.env") ?: "local")
        members.add("version", environment.getProperty("garage-flow.observability.version") ?: "dev")
    }
}
