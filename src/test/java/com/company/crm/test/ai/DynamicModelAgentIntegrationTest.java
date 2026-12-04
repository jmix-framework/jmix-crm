package com.company.crm.test.ai;

import com.company.crm.AbstractTest;
import io.jmix.dynmodelai.DynamicModelAgentService;
import io.jmix.dynmodelai.agent.llm.ChatModelResolver;
import io.jmix.dynmodelaiflowui.view.settings.AgentDynamicModelSettingsView;
import io.jmix.flowui.view.ViewRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;

class DynamicModelAgentIntegrationTest extends AbstractTest {

    @Autowired
    private DynamicModelAgentService agent;
    @Autowired
    private ViewRegistry viewRegistry;
    @Autowired
    private ChatModelResolver builderModel;
    @Autowired
    private ObjectProvider<ChatModel> chatModels;
    @Autowired
    private ObjectProvider<ChatClient.Builder> chatClientBuilders;
    @Autowired
    private OpenAiChatModel crmChatModel;

    @Test
    void agentPersistenceAndEditorAreAvailableAlongsideCrm() {
        systemAuthenticator.runWithSystem(() ->
                assertThat(agent.getConversations(PageRequest.of(0, 20))).isNotNull());
        assertThat(viewRegistry.getViewInfo("dynmod_Settings").getControllerClass())
                .isEqualTo(AgentDynamicModelSettingsView.class);
    }

    @Test
    void modelConfigurationDoesNotReplaceTheCrmAssistant() {
        assertThat(builderModel.resolve())
                .isSameAs(applicationContext.getBean("openRouterChatModel"))
                .isNotSameAs(crmChatModel);
        // The CRM assistant, AI Tools and AI Chat take the ChatModel by type: still only openAiChatModel.
        assertThat(chatModels.getIfUnique()).isSameAs(crmChatModel);
        assertThat(chatClientBuilders.getIfAvailable()).isNotNull();
        assertThat(applicationContext.getEnvironment().getProperty("jmix.dynmodel.ai.plan-approval-mode"))
                .isEqualTo("MANUAL");
    }
}
