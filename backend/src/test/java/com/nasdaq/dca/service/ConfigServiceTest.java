package com.nasdaq.dca.service;

import com.nasdaq.dca.entity.FundWatchConfig;
import com.nasdaq.dca.mapper.AlertRuleMapper;
import com.nasdaq.dca.mapper.EmailConfigMapper;
import com.nasdaq.dca.mapper.FundWatchConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfigServiceTest {

    @Mock
    private EmailConfigMapper emailConfigMapper;

    @Mock
    private FundWatchConfigMapper fundWatchConfigMapper;

    @Mock
    private AlertRuleMapper alertRuleMapper;

    @Mock
    private CryptoService cryptoService;

    @Mock
    private FundNavSyncService fundNavSyncService;

    private ConfigService configService;

    @BeforeEach
    void setUp() {
        configService = new ConfigService(emailConfigMapper, fundWatchConfigMapper, alertRuleMapper,
                cryptoService, fundNavSyncService);
    }

    @Test
    void shouldLoadCurrentFundByCurrentUserOnly() {
        FundWatchConfig fund = new FundWatchConfig();
        fund.setUserId(8L);
        fund.setFundCode("000834");
        when(fundWatchConfigMapper.selectOne(any())).thenReturn(fund);

        FundWatchConfig current = configService.currentFund(8L);

        assertThat(current.getUserId()).isEqualTo(8L);
        assertThat(current.getFundCode()).isEqualTo("000834");
    }
}
