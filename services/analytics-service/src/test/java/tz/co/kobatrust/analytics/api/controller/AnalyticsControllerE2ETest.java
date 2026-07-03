package tz.co.kobatrust.analytics.api.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.ExportReportRequest;
import tz.co.kobatrust.analytics.api.dto.response.ArrearsResponse;
import tz.co.kobatrust.analytics.api.dto.response.AttributionResponse;
import tz.co.kobatrust.analytics.api.dto.response.LoanFunnelResponse;
import tz.co.kobatrust.analytics.api.dto.response.ShareOutProjectionResponse;
import tz.co.kobatrust.analytics.application.usecase.ExportReportUseCase;
import tz.co.kobatrust.analytics.application.usecase.GetArrearsUseCase;
import tz.co.kobatrust.analytics.application.usecase.GetAttributionUseCase;
import tz.co.kobatrust.analytics.application.usecase.GetLoanFunnelUseCase;
import tz.co.kobatrust.analytics.application.usecase.GetShareOutProjectionUseCase;
import tz.co.kobatrust.analytics.infrastructure.config.TestSecurityConfig;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * End-to-end integration tests for AnalyticsController.
 * Tests all controller endpoints with @WebFluxTest to verify request/response handling.
 * Uses WebTestClient for non-blocking reactive assertions.
 * Mocks all use cases to isolate the controller layer.
 */
@WebFluxTest(AnalyticsController.class)
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AnalyticsControllerE2ETest {

	@Autowired
	private WebTestClient webTestClient;

	@MockBean
	private GetLoanFunnelUseCase getLoanFunnelUseCase;

	@MockBean
	private GetArrearsUseCase getArrearsUseCase;

	@MockBean
	private GetAttributionUseCase getAttributionUseCase;

	@MockBean
	private GetShareOutProjectionUseCase getShareOutProjectionUseCase;

	@MockBean
	private ExportReportUseCase exportReportUseCase;

	private UUID testGroupId;
	private UUID testMemberId1;
	private UUID testMemberId2;

	@BeforeEach
	void setUp() {
		testGroupId = UUID.randomUUID();
		testMemberId1 = UUID.randomUUID();
		testMemberId2 = UUID.randomUUID();

		// Setup default mock behavior for getLoanFunnelUseCase
		LoanFunnelResponse funnelResponse = new LoanFunnelResponse(
			15, 12, 10,
			new BigDecimal("0.8000"),
			new BigDecimal("0.6667"),
			LocalDateTime.now()
		);
		when(getLoanFunnelUseCase.execute(any()))
			.thenReturn(Mono.just(funnelResponse));

		// Setup default mock behavior for getArrearsUseCase
		ArrearsResponse arrearsResponse = new ArrearsResponse(new ArrayList<>(), BigDecimal.ZERO);
		when(getArrearsUseCase.execute(any()))
			.thenReturn(Mono.just(arrearsResponse));

		// Setup default mock behavior for getAttributionUseCase
		AttributionResponse attributionResponse = new AttributionResponse(new ArrayList<>());
		when(getAttributionUseCase.execute(any()))
			.thenReturn(Mono.just(attributionResponse));

		// Setup default mock behavior for getShareOutProjectionUseCase
		ShareOutProjectionResponse projectionResponse = new ShareOutProjectionResponse(
			new BigDecimal("2000000.00"),
			new ArrayList<>()
		);
		when(getShareOutProjectionUseCase.execute(any()))
			.thenReturn(Mono.just(projectionResponse));

		// Setup default mock behavior for exportReportUseCase
		when(exportReportUseCase.execute(any()))
			.thenReturn(Mono.just("funnel_metric_1,funnel_metric_2\n15,12\n".getBytes()));
	}

	/**
	 * Test: GET /groups/{groupId}/funnel returns 200 with valid LoanFunnelResponse
	 */
	@Test
	void getLoanFunnel_success() {
		webTestClient.get()
			.uri("/api/analytics/groups/{groupId}/funnel", testGroupId)
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.requestedCount").isEqualTo(15)
			.jsonPath("$.approvedCount").isEqualTo(12)
			.jsonPath("$.disbursedCount").isEqualTo(10)
			.jsonPath("$.approvalRate").isNotEmpty()
			.jsonPath("$.disbursementRate").isNotEmpty()
			.jsonPath("$.asOf").isNotEmpty();
	}

	/**
	 * Test: GET /groups/{groupId}/arrears returns 200 with valid ArrearsResponse
	 */
	@Test
	void getArrears_success() {
		webTestClient.get()
			.uri("/api/analytics/groups/{groupId}/arrears", testGroupId)
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.memberArrears").isArray()
			.jsonPath("$.totalOutstandingAcrossGroup").isNotEmpty();
	}

	/**
	 * Test: GET /groups/{groupId}/arrears with memberId filter returns 200
	 */
	@Test
	void getArrears_withMemberFilter() {
		webTestClient.get()
			.uri("/api/analytics/groups/{groupId}/arrears?memberId={memberId}", testGroupId, testMemberId1)
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.memberArrears").isArray();
	}

	/**
	 * Test: GET /groups/{groupId}/attribution returns 200 with valid AttributionResponse
	 */
	@Test
	void getAttribution_success() {
		webTestClient.get()
			.uri("/api/analytics/groups/{groupId}/attribution", testGroupId)
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.memberAttribution").isArray();
	}

	/**
	 * Test: GET /groups/{groupId}/attribution with memberId filter returns 200
	 */
	@Test
	void getAttribution_withMemberFilter() {
		webTestClient.get()
			.uri("/api/analytics/groups/{groupId}/attribution?memberId={memberId}", testGroupId, testMemberId1)
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.memberAttribution").isArray();
	}

	/**
	 * Test: GET /groups/{groupId}/projection returns 200 with valid ShareOutProjectionResponse
	 */
	@Test
	void getShareOutProjection_success() {
		webTestClient.get()
			.uri("/api/analytics/groups/{groupId}/projection", testGroupId)
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.currentPoolBalance").isEqualTo(2000000.00)
			.jsonPath("$.projections").isArray();
	}

	/**
	 * Test: GET /groups/{groupId}/projection with memberId filter returns 200
	 */
	@Test
	void getShareOutProjection_withMemberFilter() {
		webTestClient.get()
			.uri("/api/analytics/groups/{groupId}/projection?memberId={memberId}", testGroupId, testMemberId1)
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.currentPoolBalance").isNotEmpty()
			.jsonPath("$.projections").isArray();
	}

	/**
	 * Test: POST /export with valid CSV request returns 200 with CSV bytes.
	 * Request body validation is handled at the use case layer; this test
	 * verifies successful response when use case returns data.
	 */
	@Test
	void exportReport_csv_success() {
		String requestBody = String.format("""
			{
				"groupId": "%s",
				"reportType": "FUNNEL",
				"format": "CSV"
			}
			""", testGroupId);

		webTestClient.post()
			.uri("/api/analytics/export")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(requestBody)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().exists("Content-Disposition")
			.expectBody(byte[].class)
			.value(csv -> assertThat(csv).isNotEmpty());
	}
}
