package com.company.crm.ai.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import java.time.Duration;
import java.util.Map;

/**
 * The Dynamic Model AI Builder's own models. The Builder calls the {@code ChatModel} bean named by
 * {@code jmix.dynmodel.ai.model.bean}: {@code openRouterChatModel}, {@code claudeChatModel} or the CRM's
 * {@code openAiChatModel}. The beans here are no autowiring candidates, so the CRM AI assistant, AI Tools and
 * AI Chat keep the single {@code openAiChatModel} they take by type.
 */
@Configuration(proxyBeanMethods = false)
public class DynamicModelAgentConfiguration {

    private static final Logger log = LoggerFactory.getLogger(DynamicModelAgentConfiguration.class);

    @Bean(defaultCandidate = false)
    ChatModel openRouterChatModel(@Value("${crm.dynmodel.openrouter.model}") String model,
                                  @Value("${crm.dynmodel.openrouter.api-key}") String apiKey,
                                  @Value("${crm.dynmodel.max-output-tokens}") int maxOutputTokens) {
        return OpenAiChatModel.builder().options(OpenAiChatOptions.builder()
                .model(model).baseUrl("https://openrouter.ai/api/v1").apiKey(apiKey).maxRetries(0)
                .maxTokens(maxOutputTokens)
                .extraBody(Map.of(
                        "provider", Map.of("require_parameters", true),
                        "reasoning", Map.of("enabled", false)))
                .build()).build();
    }

    /** Direct Anthropic connection, built only on the stand that picks it (aura-dark with ANTHROPIC_API_KEY). */
    @Bean(defaultCandidate = false)
    @ConditionalOnProperty(name = "jmix.dynmodel.ai.model.bean", havingValue = "claudeChatModel")
    ChatModel claudeChatModel(@Value("${crm.dynmodel.claude.model}") String model,
                              @Value("${crm.dynmodel.claude.api-key}") String apiKey,
                              @Value("${crm.dynmodel.max-output-tokens}") int maxOutputTokens) {
        return AnthropicChatModel.builder().options(AnthropicChatOptions.builder()
                .model(model).apiKey(apiKey).baseUrl("https://api.anthropic.com")
                .maxTokens(maxOutputTokens).maxRetries(0).timeout(Duration.ofMinutes(4))
                .thinkingDisabled().build()).build();
    }

    @EventListener
    void logBuilderModel(ApplicationReadyEvent event) {
        var context = event.getApplicationContext();
        String bean = context.getEnvironment().getProperty("jmix.dynmodel.ai.model.bean", "");
        // A missing bean is reported by the Builder itself at start.
        if (context.containsBean(bean) && context.getBean(bean) instanceof ChatModel model) {
            log.info("Dynamic Model AI Builder model: bean '{}', {}", bean, model.getDefaultOptions().getModel());
        }
    }
}
