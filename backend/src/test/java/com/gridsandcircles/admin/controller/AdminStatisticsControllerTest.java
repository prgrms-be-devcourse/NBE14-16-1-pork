package com.gridsandcircles.admin.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.gridsandcircles.admin.repository.AdminStatisticsRepository;
import com.gridsandcircles.admin.repository.AdminTopProductRepository;
import com.gridsandcircles.admin.repository.DailySalesProjection;
import com.gridsandcircles.admin.repository.TopProductProjection;

@SpringBootTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:pork41_controller_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
	"spring.jpa.hibernate.ddl-auto=create-drop",
	"spring.h2.console.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminStatisticsControllerTest {

	private static final String URL = "/api/v1/admin/statistics/sales";
	private static final String OPEN_API_OPERATION =
		"$['paths']['/api/v1/admin/statistics/sales']['get']";

	private static final String TOP_URL = "/api/v1/admin/statistics/top-products";
	private static final String TOP_OPEN_API_OPERATION =
		"$['paths']['/api/v1/admin/statistics/top-products']['get']";

	private static final LocalDate START_DATE = LocalDate.of(2026, 11, 29);
	private static final LocalDate END_DATE = LocalDate.of(2026, 12, 1);

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AdminStatisticsRepository adminStatisticsRepository;

	@MockitoBean
	private AdminTopProductRepository adminTopProductRepository;

	@Test
	@DisplayName("일별 매출을 공통 응답 형식으로 반환하고 주문이 없는 날짜를 0으로 채운다")
	void getDailySales() throws Exception {
		givenSales(START_DATE, END_DATE,
			projection(START_DATE, 18000L, 2L),
			projection(END_DATE, 12000L, 1L));

		mockMvc.perform(salesRequest(START_DATE.toString(), END_DATE.toString())
				.param("period", "DAILY")
				.header(HttpHeaders.ORIGIN, "http://localhost:3000"))
			.andExpect(status().isOk())
			.andExpect(header().string(
				HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.totalSales").value(30000))
			.andExpect(jsonPath("$.content.totalOrders").value(3))
			.andExpect(jsonPath("$.content.averageOrderAmount").value(10000))
			.andExpect(jsonPath("$.content.items").isArray())
			.andExpect(jsonPath("$.content.items.length()").value(3))
			.andExpect(jsonPath("$.content.items[0].period").value("2026-11-29"))
			.andExpect(jsonPath("$.content.items[0].sales").value(18000))
			.andExpect(jsonPath("$.content.items[0].orderCount").value(2))
			.andExpect(jsonPath("$.content.items[1].period").value("2026-11-30"))
			.andExpect(jsonPath("$.content.items[1].sales").value(0))
			.andExpect(jsonPath("$.content.items[1].orderCount").value(0))
			.andExpect(jsonPath("$.content.items[2].period").value("2026-12-01"))
			.andExpect(jsonPath("$.content.items[2].sales").value(12000))
			.andExpect(jsonPath("$.content.items[2].orderCount").value(1));

		then(adminStatisticsRepository).should().findDailySales(
			START_DATE.atStartOfDay(), END_DATE.plusDays(1).atStartOfDay());

		then(adminStatisticsRepository).shouldHaveNoMoreInteractions();
	}

	@Test
	@DisplayName("집계 단위를 생략하면 일별로 조회하고 주문이 없으면 모든 값을 0으로 반환한다")
	void getSalesByDefaultWithoutOrders() throws Exception {
		givenSales(START_DATE, END_DATE);

		mockMvc.perform(salesRequest(START_DATE.toString(), END_DATE.toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.totalSales").value(0))
			.andExpect(jsonPath("$.content.totalOrders").value(0))
			.andExpect(jsonPath("$.content.averageOrderAmount").value(0))
			.andExpect(jsonPath("$.content.items.length()").value(3))
			.andExpect(jsonPath("$.content.items[0].period").value("2026-11-29"))
			.andExpect(jsonPath("$.content.items[1].period").value("2026-11-30"))
			.andExpect(jsonPath("$.content.items[2].period").value("2026-12-01"))
			.andExpect(jsonPath("$.content.items[*].sales").value(contains(0, 0, 0)))
			.andExpect(jsonPath("$.content.items[*].orderCount").value(contains(0, 0, 0)));

		then(adminStatisticsRepository).should().findDailySales(
			START_DATE.atStartOfDay(), END_DATE.plusDays(1).atStartOfDay());
	}

	@Test
	@DisplayName("월별 매출 조회 시 같은 월의 매출과 주문 건수를 합산한다")
	void getMonthlySales() throws Exception {
		givenSales(START_DATE, END_DATE,
			projection(START_DATE, 5000L, 1L),
			projection(START_DATE.plusDays(1), 13000L, 1L),
			projection(END_DATE, 12000L, 1L));

		mockMvc.perform(salesRequest(START_DATE.toString(), END_DATE.toString())
				.param("period", "MONTHLY"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content.totalSales").value(30000))
			.andExpect(jsonPath("$.content.totalOrders").value(3))
			.andExpect(jsonPath("$.content.averageOrderAmount").value(10000))
			.andExpect(jsonPath("$.content.items.length()").value(2))
			.andExpect(jsonPath("$.content.items[0].period").value("2026-11"))
			.andExpect(jsonPath("$.content.items[0].sales").value(18000))
			.andExpect(jsonPath("$.content.items[0].orderCount").value(2))
			.andExpect(jsonPath("$.content.items[1].period").value("2026-12"))
			.andExpect(jsonPath("$.content.items[1].sales").value(12000))
			.andExpect(jsonPath("$.content.items[1].orderCount").value(1));

		then(adminStatisticsRepository).should().findDailySales(
			START_DATE.atStartOfDay(), END_DATE.plusDays(1).atStartOfDay());
	}

	@Test
	@DisplayName("Integer 범위를 초과하는 금액도 정확한 JSON 숫자로 반환한다")
	void getSalesWithLargeAmount() throws Exception {
		givenSales(START_DATE, START_DATE,
			projection(START_DATE, 3000000001L, 2L));

		mockMvc.perform(salesRequest(START_DATE.toString(), START_DATE.toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content.totalSales").value(3000000001L))
			.andExpect(jsonPath("$.content.totalOrders").value(2))
			.andExpect(jsonPath("$.content.averageOrderAmount").value(1500000001))
			.andExpect(jsonPath("$.content.items[0].sales").value(3000000001L));
	}

	@Test
	@DisplayName("시작일과 종료일을 모두 생략하면 40001을 반환한다")
	void rejectMissingDates() throws Exception {
		assertBadRequest(get(URL), 40001);
	}

	@ParameterizedTest
	@ValueSource(strings = {"startDate", "endDate"})
	@DisplayName("필수 날짜 파라미터 중 하나를 생략하면 40001을 반환한다")
	void rejectMissingDate(String missingParameter) throws Exception {
		String otherParameter = "startDate".equals(missingParameter) ? "endDate" : "startDate";

		assertBadRequest(
			get(URL).param(otherParameter, START_DATE.toString()), 40001);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"",
		"2026/11/29",
		"2026-2-01",
		"2026-02-30",
		"2026-11-29T00:00:00",
		"2026-11-29+09:00",
		"+10000-01-01",
		" 2026-11-29 "
	})
	@DisplayName("정확한 날짜 형식이 아니거나 존재하지 않는 날짜이면 40001을 반환한다")
	void rejectInvalidDate(String invalidDate) throws Exception {
		assertBadRequest(
			salesRequest(invalidDate, END_DATE.toString()), 40001);

		assertBadRequest(
			salesRequest(START_DATE.toString(), invalidDate), 40001);
	}

	@ParameterizedTest
	@ValueSource(strings = {"WEEKLY", "daily", "", " DAILY"})
	@DisplayName("허용하지 않는 집계 단위이면 40001을 반환한다")
	void rejectInvalidPeriod(String invalidPeriod) throws Exception {
		assertBadRequest(
			salesRequest(START_DATE.toString(), END_DATE.toString())
				.param("period", invalidPeriod),
			40001);
	}

	@Test
	@DisplayName("시작일이 종료일보다 늦으면 40005를 반환한다")
	void rejectReversedDateRange() throws Exception {
		assertBadRequest(
			salesRequest(END_DATE.toString(), START_DATE.toString()), 40005);
	}

	@Test
	@DisplayName("조회 기간이 366일을 초과하면 40005를 반환한다")
	void rejectTooLongDateRange() throws Exception {
		assertBadRequest(
			salesRequest("2024-01-01", "2025-01-01"), 40005);
	}

	@Test
	@DisplayName("윤년을 포함하여 정확히 366일인 조회는 허용한다")
	void allowMaximumDateRange() throws Exception {
		LocalDate startDate = LocalDate.of(2024, 1, 1);
		LocalDate endDate = LocalDate.of(2024, 12, 31);

		givenSales(startDate, endDate);

		mockMvc.perform(salesRequest(startDate.toString(), endDate.toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content.items.length()").value(366))
			.andExpect(jsonPath("$.content.items[0].period").value("2024-01-01"))
			.andExpect(jsonPath("$.content.items[59].period").value("2024-02-29"))
			.andExpect(jsonPath("$.content.items[365].period").value("2024-12-31"));

		then(adminStatisticsRepository).should().findDailySales(
			startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay());
	}

	@ParameterizedTest
	@ValueSource(strings = {"http://localhost:3000", "http://localhost:5173"})
	@DisplayName("허용된 프런트엔드 출처의 CORS 사전 요청을 허용한다")
	void corsAllowedOrigin(String origin) throws Exception {
		mockMvc.perform(options(URL)
				.header(HttpHeaders.ORIGIN, origin)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin))
			.andExpect(header().string(
				HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("GET")));

		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("허용되지 않은 프런트엔드 출처의 CORS 사전 요청을 거부한다")
	void corsDisallowedOrigin() throws Exception {
		mockMvc.perform(options(URL)
				.header(HttpHeaders.ORIGIN, "https://evil.example.com")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isForbidden())
			.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));

		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("Swagger에 매출 통계 API와 날짜 및 집계 단위 명세가 등록된다")
	void getOpenApiDocumentation() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath(OPEN_API_OPERATION).exists())
			.andExpect(jsonPath(OPEN_API_OPERATION + ".tags").value(contains("관리자 통계")))
			.andExpect(jsonPath(OPEN_API_OPERATION + ".parameters[?(@.name == 'startDate')].required")
				.value(contains(true)))
			.andExpect(jsonPath(OPEN_API_OPERATION + ".parameters[?(@.name == 'endDate')].required")
				.value(contains(true)))
			.andExpect(jsonPath(OPEN_API_OPERATION + ".parameters[?(@.name == 'startDate')].schema.format")
				.value(contains("date")))
			.andExpect(jsonPath(OPEN_API_OPERATION + ".parameters[?(@.name == 'endDate')].schema.format")
				.value(contains("date")))
			.andExpect(jsonPath(OPEN_API_OPERATION + ".parameters[?(@.name == 'period')].schema.default")
				.value(contains("DAILY")))
			.andExpect(jsonPath(OPEN_API_OPERATION + ".parameters[?(@.name == 'period')].schema.enum")
				.value(contains(containsInAnyOrder("DAILY", "MONTHLY"))))
			.andExpect(jsonPath(OPEN_API_OPERATION + ".responses['200']").exists())
			.andExpect(jsonPath(OPEN_API_OPERATION + ".responses['400']").exists());

		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("인기 원두 TOP 3를 공통 응답 형식과 판매량 순서대로 반환한다")
	void getTopProducts() throws Exception {
		givenTopProducts(START_DATE, END_DATE,
			topProjection(2, "Columbia", 120L),
			topProjection(7, "Brazil", 120L),
			topProjection(4, "Ethiopia", 80L));

		mockMvc.perform(topRequest(START_DATE.toString(), END_DATE.toString())
				.header(HttpHeaders.ORIGIN, "http://localhost:3000"))
			.andExpect(status().isOk())
			.andExpect(header().string(
				HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content").isArray())
			.andExpect(jsonPath("$.content.length()").value(3))
			.andExpect(jsonPath("$.content[0].productId").value(2))
			.andExpect(jsonPath("$.content[0].productName").value("Columbia"))
			.andExpect(jsonPath("$.content[0].totalQuantity").value(120))
			.andExpect(jsonPath("$.content[1].productId").value(7))
			.andExpect(jsonPath("$.content[1].productName").value("Brazil"))
			.andExpect(jsonPath("$.content[1].totalQuantity").value(120))
			.andExpect(jsonPath("$.content[2].productId").value(4))
			.andExpect(jsonPath("$.content[2].productName").value("Ethiopia"))
			.andExpect(jsonPath("$.content[2].totalQuantity").value(80));

		then(adminTopProductRepository).should().findTopProducts(
			START_DATE.atStartOfDay(), END_DATE.plusDays(1).atStartOfDay(),
			PageRequest.of(0, 3));

		then(adminTopProductRepository).shouldHaveNoMoreInteractions();
		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("판매 상품이 3개 미만이면 조회된 상품만 반환한다")
	void getFewerTopProducts() throws Exception {
		givenTopProducts(START_DATE, END_DATE,
			topProjection(1, "Columbia", 5L));

		mockMvc.perform(topRequest(START_DATE.toString(), END_DATE.toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content.length()").value(1))
			.andExpect(jsonPath("$.content[0].productId").value(1))
			.andExpect(jsonPath("$.content[0].totalQuantity").value(5));
	}

	@Test
	@DisplayName("판매 이력이 없으면 null이 아닌 빈 배열을 반환한다")
	void getTopProductsWithoutOrders() throws Exception {
		givenTopProducts(START_DATE, END_DATE);

		mockMvc.perform(topRequest(START_DATE.toString(), END_DATE.toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content").isArray())
			.andExpect(jsonPath("$.content.length()").value(0));

		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("Integer 범위를 초과하는 판매 수량도 정확히 반환한다")
	void getTopProductsWithLargeQuantity() throws Exception {
		givenTopProducts(START_DATE, START_DATE,
			topProjection(1, "Columbia", 3000000001L));

		mockMvc.perform(topRequest(START_DATE.toString(), START_DATE.toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content[0].totalQuantity").value(3000000001L));

		then(adminTopProductRepository).should().findTopProducts(
			START_DATE.atStartOfDay(), START_DATE.plusDays(1).atStartOfDay(),
			PageRequest.of(0, 3));
	}

	@Test
	@DisplayName("인기 원두 조회 날짜를 모두 생략하면 40001을 반환한다")
	void rejectTopProductsMissingDates() throws Exception {
		assertTopBadRequest(get(TOP_URL), 40001);
	}

	@ParameterizedTest
	@ValueSource(strings = {"startDate", "endDate"})
	@DisplayName("인기 원두 조회 필수 날짜를 생략하면 40001을 반환한다")
	void rejectTopProductsMissingDate(String missingParameter) throws Exception {
		String otherParameter = "startDate".equals(missingParameter) ? "endDate" : "startDate";

		assertTopBadRequest(
			get(TOP_URL).param(otherParameter, START_DATE.toString()), 40001);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"",
		"2026/11/29",
		"2026-2-01",
		"2026-02-30",
		"2026-11-29T00:00:00",
		"2026-11-29+09:00",
		"+10000-01-01",
		" 2026-11-29 "
	})
	@DisplayName("인기 원두 조회 날짜 형식 오류는 40001을 반환한다")
	void rejectTopProductsInvalidDate(String invalidDate) throws Exception {
		assertTopBadRequest(
			topRequest(invalidDate, END_DATE.toString()), 40001);

		assertTopBadRequest(
			topRequest(START_DATE.toString(), invalidDate), 40001);
	}

	@Test
	@DisplayName("인기 원두 조회 시작일이 종료일보다 늦으면 40005를 반환한다")
	void rejectTopProductsReversedRange() throws Exception {
		assertTopBadRequest(
			topRequest(END_DATE.toString(), START_DATE.toString()), 40005);
	}

	@Test
	@DisplayName("인기 원두 조회 기간이 366일을 초과하면 40005를 반환한다")
	void rejectTopProductsTooLongRange() throws Exception {
		assertTopBadRequest(
			topRequest("2024-01-01", "2025-01-01"), 40005);
	}

	@Test
	@DisplayName("인기 원두 조회 기간이 정확히 366일이면 허용한다")
	void allowTopProductsMaximumRange() throws Exception {
		LocalDate startDate = LocalDate.of(2024, 1, 1);
		LocalDate endDate = LocalDate.of(2024, 12, 31);

		givenTopProducts(startDate, endDate);

		mockMvc.perform(topRequest(startDate.toString(), endDate.toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content").isArray())
			.andExpect(jsonPath("$.content.length()").value(0));

		then(adminTopProductRepository).should().findTopProducts(
			startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay(),
			PageRequest.of(0, 3));
	}

	@ParameterizedTest
	@ValueSource(strings = {"http://localhost:3000", "http://localhost:5173"})
	@DisplayName("인기 원두 API의 허용된 CORS 사전 요청은 성공한다")
	void topProductsCorsAllowedOrigin(String origin) throws Exception {
		mockMvc.perform(options(TOP_URL)
				.header(HttpHeaders.ORIGIN, origin)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin))
			.andExpect(header().string(
				HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("GET")));

		then(adminTopProductRepository).shouldHaveNoInteractions();
		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("인기 원두 API의 허용되지 않은 CORS 사전 요청은 거부한다")
	void topProductsCorsDisallowedOrigin() throws Exception {
		mockMvc.perform(options(TOP_URL)
				.header(HttpHeaders.ORIGIN, "https://evil.example.com")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isForbidden())
			.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));

		then(adminTopProductRepository).shouldHaveNoInteractions();
		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("Swagger에 인기 원두 API와 필수 날짜 및 오류 응답이 등록된다")
	void getTopProductsOpenApiDocumentation() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath(OPEN_API_OPERATION).exists())
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION).exists())
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".tags").value(contains("관리자 통계")))
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".parameters[*].name")
				.value(containsInAnyOrder("startDate", "endDate")))
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".parameters[?(@.name == 'startDate')].required")
				.value(contains(true)))
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".parameters[?(@.name == 'endDate')].required")
				.value(contains(true)))
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".parameters[?(@.name == 'startDate')].schema.format")
				.value(contains("date")))
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".parameters[?(@.name == 'endDate')].schema.format")
				.value(contains("date")))
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".responses['200']").exists())
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".responses['400']").exists())
			.andExpect(jsonPath(TOP_OPEN_API_OPERATION + ".responses['200'].content['application/json'].schema")
				.exists());

		then(adminTopProductRepository).shouldHaveNoInteractions();
		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	private MockHttpServletRequestBuilder topRequest(String startDate, String endDate) {
		return get(TOP_URL)
			.param("startDate", startDate)
			.param("endDate", endDate);
	}

	private void assertTopBadRequest(MockHttpServletRequestBuilder request, int code) throws Exception {
		assertBadRequest(request, code);

		then(adminTopProductRepository).shouldHaveNoInteractions();
	}

	private void givenTopProducts(LocalDate startDate, LocalDate endDate, TopProductProjection... projections) {
		given(adminTopProductRepository.findTopProducts(
			startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay(),
			PageRequest.of(0, 3)))
			.willReturn(List.of(projections));
	}

	private TopProductProjection topProjection(int productId, String productName, long totalQuantity) {
		TopProductProjection projection = mock(TopProductProjection.class);

		given(projection.getProductId()).willReturn(productId);
		given(projection.getProductName()).willReturn(productName);
		given(projection.getTotalQuantity()).willReturn(totalQuantity);

		return projection;
	}

	private MockHttpServletRequestBuilder salesRequest(String startDate, String endDate) {
		return get(URL)
			.param("startDate", startDate)
			.param("endDate", endDate);
	}

	private void assertBadRequest(MockHttpServletRequestBuilder request, int code) throws Exception {
		mockMvc.perform(request)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(code))
			.andExpect(jsonPath("$.message").isNotEmpty())
			.andExpect(jsonPath("$.content").value(nullValue()));

		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	private void givenSales(LocalDate startDate, LocalDate endDate, DailySalesProjection... projections) {
		given(adminStatisticsRepository.findDailySales(
			startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay()))
			.willReturn(List.of(projections));
	}

	private DailySalesProjection projection(LocalDate date, long sales, long orderCount) {
		DailySalesProjection projection = mock(DailySalesProjection.class);

		given(projection.getSalesDate()).willReturn(date);
		given(projection.getSales()).willReturn(sales);
		given(projection.getOrderCount()).willReturn(orderCount);

		return projection;
	}
}
