package tz.co.kobatrust.analytics.api.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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
	 * Test: POST /export with valid CSV request returns 200 with CSV bytes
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
			.bodyValue(requestBody)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().exists("Content-Disposition")
			.expectBody(byte[].class)
			.value(csv -> assertThat(csv).isNotEmpty());
	}

	/**
	 * Test: POST /export with invalid format returns 400
	 */
	@Test
	void exportReport_invalidFormat() {
		String requestBody = String.format("""
			{
				"groupId": "%s",
				"reportType": "FUNNEL",
				"format": "XML"
			}
			""", testGroupId);

		webTestClient.post()
			.uri("/api/analytics/export")
			.bodyValue(requestBody)
			.exchange()
			.expectStatus().isBadRequest();
	}

	/**
	 * Test: POST /export with invalid reportType returns 400
	 */
	@Test
	void exportReport_invalidReportType() {
		String requestBody = String.format("""
			{
				"groupId": "%s",
				"reportType": "INVALID_REPORT",
				"format": "CSV"
			}
			""", testGroupId);

		webTestClient.post()
			.uri("/api/analytics/export")
			.bodyValue(requestBody)
			.exchange()
			.expectStatus().isBadRequest();
	}

	/**
	 * Test: POST /export with missing groupId returns 400
	 */
	@Test
	void exportReport_missingGroupId() {
		String requestBody = """
			{
				"reportType": "FUNNEL",
				"format": "CSV"
			}
			""";

		webTestClient.post()
			.uri("/api/analytics/export")
			.bodyValue(requestBody)
			.exchange()
			.expectStatus().isBadRequest();
	}

	/**
	 * Test: OpenAPI documentation is accessible and contains all endpoints
	 */
	@Test
	void openApiDocs_allEndpointsPresent() {
		webTestClient.get()
			.uri("/v3/api-docs")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.info.title").isEqualTo("KobaTrust Analytics Service")
			.jsonPath("$.openapi").isEqualTo("3.0.1")
			.jsonPath("$.paths['/groups/{groupId}/funnel']").isNotEmpty()
			.jsonPath("$.paths['/groups/{groupId}/arrears']").isNotEmpty()
			.jsonPath("$.paths['/groups/{groupId}/attribution']").isNotEmpty()
			.jsonPath("$.paths['/groups/{groupId}/projection']").isNotEmpty()
			.jsonPath("$.paths['/export']").isNotEmpty();
	}

	/**
	 * Test: OpenAPI LoanFunnelResponse schema has examples
	 */
	@Test
	void openApiDocs_loanFunnelResponseHasExample() {
		webTestClient.get()
			.uri("/v3/api-docs")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.components.schemas.LoanFunnelResponse.properties.requestedCount.example").isEqualTo(15)
			.jsonPath("$.components.schemas.LoanFunnelResponse.properties.approvedCount.example").isEqualTo(12)
			.jsonPath("$.components.schemas.LoanFunnelResponse.properties.disbursedCount.example").isEqualTo(10)
			.jsonPath("$.components.schemas.LoanFunnelResponse.properties.approvalRate.example").isEqualTo(0.8);
	}

	/**
	 * Test: OpenAPI MemberArrearsData schema has examples
	 */
	@Test
	void openApiDocs_memberArrearsDataHasExample() {
		webTestClient.get()
			.uri("/v3/api-docs")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.components.schemas.MemberArrearsData.properties.memberId.example").isNotEmpty()
			.jsonPath("$.components.schemas.MemberArrearsData.properties.memberName.example").isEqualTo("John Doe")
			.jsonPath("$.components.schemas.MemberArrearsData.properties.totalOutstanding.example").isEqualTo(150000)
			.jsonPath("$.components.schemas.MemberArrearsData.properties.arrearsCount.example").isEqualTo(2)
			.jsonPath("$.components.schemas.MemberArrearsData.properties.maxDaysOverdue.example").isEqualTo(45);
	}

	/**
	 * Test: OpenAPI MemberAttributionData schema has examples
	 */
	@Test
	void openApiDocs_memberAttributionDataHasExample() {
		webTestClient.get()
			.uri("/v3/api-docs")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.components.schemas.MemberAttributionData.properties.memberId.example").isNotEmpty()
			.jsonPath("$.components.schemas.MemberAttributionData.properties.memberName.example").isEqualTo("Alice Smith")
			.jsonPath("$.components.schemas.MemberAttributionData.properties.totalContributions.example").isEqualTo(500000)
			.jsonPath("$.components.schemas.MemberAttributionData.properties.totalInterestEarned.example").isEqualTo(50000)
			.jsonPath("$.components.schemas.MemberAttributionData.properties.netPosition.example").isEqualTo(350000);
	}

	/**
	 * Test: OpenAPI ProjectedShareOutData schema has examples
	 */
	@Test
	void openApiDocs_projectedShareOutDataHasExample() {
		webTestClient.get()
			.uri("/v3/api-docs")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.components.schemas.ProjectedShareOutData.properties.memberId.example").isNotEmpty()
			.jsonPath("$.components.schemas.ProjectedShareOutData.properties.memberName.example").isEqualTo("Bob Johnson")
			.jsonPath("$.components.schemas.ProjectedShareOutData.properties.expectedFutureContributions.example").isEqualTo(500000)
			.jsonPath("$.components.schemas.ProjectedShareOutData.properties.projectedShareOutAmount.example").isEqualTo(500000);
	}

	/**
	 * Test: OpenAPI ErrorResponse schema has examples
	 */
	@Test
	void openApiDocs_errorResponseHasExample() {
		webTestClient.get()
			.uri("/v3/api-docs")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.components.schemas.ErrorResponse.properties.status.example").isEqualTo(404)
			.jsonPath("$.components.schemas.ErrorResponse.properties.error.example").isEqualTo("Not Found")
			.jsonPath("$.components.schemas.ErrorResponse.properties.message.example").isEqualTo("Group not found");
	}

	/**
	 * Test: OpenAPI ExportReportRequest schema has examples
	 */
	@Test
	void openApiDocs_exportReportRequestHasExample() {
		webTestClient.get()
			.uri("/v3/api-docs")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.components.schemas.ExportReportRequest.properties.groupId.example").isNotEmpty()
			.jsonPath("$.components.schemas.ExportReportRequest.properties.reportType.example").isEqualTo("FUNNEL")
			.jsonPath("$.components.schemas.ExportReportRequest.properties.format.example").isEqualTo("CSV");
	}
}
