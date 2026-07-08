package com.nasdaq.dca.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nasdaq.dca.entity.FundNav;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FundNavSyncServiceTest {

    @Test
    void shouldParseEastmoneyFundNavs() {
        String json = """
                {
                  "Data": {
                    "LSJZList": [
                      {
                        "FSRQ": "2026-07-06",
                        "DWJZ": "6.3876",
                        "LJJZ": "6.3876"
                      },
                      {
                        "FSRQ": "2026-07-03",
                        "DWJZ": "6.3060",
                        "LJJZ": "6.3060"
                      }
                    ]
                  },
                  "ErrCode": 0,
                  "ErrMsg": null
                }
                """;
        FundNavSyncService service = new FundNavSyncService(
                new ObjectMapper(),
                null,
                null,
                "http://api.fund.eastmoney.com/f10/lsjz",
                20
        );

        List<FundNav> navs = service.parseFundNavs("000834", json);

        assertThat(navs).hasSize(2);
        assertThat(navs.get(0).getFundCode()).isEqualTo("000834");
        assertThat(navs.get(0).getNavDate()).hasToString("2026-07-06");
        assertThat(navs.get(0).getUnitNav()).isEqualByComparingTo("6.3876");
        assertThat(navs.get(0).getAccumulatedNav()).isEqualByComparingTo("6.3876");
        assertThat(navs.get(0).getEstimatedNav()).isEqualByComparingTo("6.3876");
        assertThat(navs.get(0).getDataSource()).isEqualTo("EASTMONEY");
    }
}
