package com.timeagent.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import com.timeagent.wechat.WeChatGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WechatDebugController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("local")
class WechatDebugControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WeChatGateway weChatGateway;

    @MockBean
    private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    @Test
    void shouldUseGlobalExceptionFormatForBizException() throws Exception {
        when(weChatGateway.handleIncomingMessage("u001", "unknown", null))
                .thenThrow(new BizException(ErrorCode.INVALID_COMMAND));

        mockMvc.perform(post("/api/v1/schedules/wechat/debug")
                        .param("wechatId", "u001")
                        .param("content", "unknown"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("TA-4001"));
    }

    @Test
    void shouldReturnWechatReplanSummaryInApiResponse() throws Exception {
        when(weChatGateway.handleIncomingMessage("u001", "插单 写周报", null))
                .thenReturn("紧急插单已安排：写周报，已重排今日后续任务。\n 影响任务数=2，回退策略=NONE");

        mockMvc.perform(post("/api/v1/schedules/wechat/debug")
                        .param("wechatId", "u001")
                        .param("content", "插单 写周报"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.containsString("影响任务数=2")));
    }
}
