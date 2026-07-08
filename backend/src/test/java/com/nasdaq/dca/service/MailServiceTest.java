package com.nasdaq.dca.service;

import com.nasdaq.dca.config.MailProperties;
import com.nasdaq.dca.entity.MailSendLog;
import com.nasdaq.dca.mapper.MailSendLogMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MailServiceTest {

    @Test
    void shouldRejectSendWhenSystemMailPasswordIsMissing() {
        MailProperties properties = new MailProperties();
        properties.setPassword("");
        MailSendLogMapper mailSendLogMapper = mock(MailSendLogMapper.class);
        MailService mailService = new MailService(properties, mailSendLogMapper);

        assertThatThrownBy(() -> mailService.sendTest(8L, "member@example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("系统邮箱未配置");
        ArgumentCaptor<MailSendLog> captor = ArgumentCaptor.forClass(MailSendLog.class);
        verify(mailSendLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getToEmail()).isEqualTo("member@example.com");
        assertThat(captor.getValue().getSendStatus()).isEqualTo("FAILED");
    }
}
