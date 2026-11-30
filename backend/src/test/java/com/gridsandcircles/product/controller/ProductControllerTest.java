package com.gridsandcircles.product.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.dto.ProductResponse;
import com.gridsandcircles.product.service.ProductService;

@WebMvcTest(ProductController.class)
@ActiveProfiles("test")
class ProductControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ProductService productService;

	@Test
	@DisplayName("GET /api/v1/products - 상품 목록을 공통 응답 형식으로 반환한다")
	void getProducts() throws Exception {
		given(productService.getProducts()).willReturn(List.of(
			new ProductResponse(1, "Columbia Nariño", 5000, "콜롬비아 원두", "https://example.com/1.png"),
			new ProductResponse(2, "Brazil Serra", 6000, null, null)
		));

		mockMvc.perform(get("/api/v1/products"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.length()").value(2))
			.andExpect(jsonPath("$.content[0].productId").value(1))
			.andExpect(jsonPath("$.content[0].name").value("Columbia Nariño"))
			.andExpect(jsonPath("$.content[0].price").value(5000))
			.andExpect(jsonPath("$.content[0].description").value("콜롬비아 원두"))
			.andExpect(jsonPath("$.content[0].imageUrl").value("https://example.com/1.png"))
			.andExpect(jsonPath("$.content[0].isDeleted").doesNotExist())
			.andExpect(jsonPath("$.content[1].description").value(nullValue()));
	}

	@Test
	@DisplayName("GET /api/v1/products/{productId} - 상품 상세를 반환한다")
	void getProduct() throws Exception {
		given(productService.getProduct(1))
			.willReturn(new ProductResponse(1, "Columbia Nariño", 5000, "콜롬비아 원두", null));

		mockMvc.perform(get("/api/v1/products/1"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.productId").value(1))
			.andExpect(jsonPath("$.content.name").value("Columbia Nariño"));
	}

	@Test
	@DisplayName("GET /api/v1/products/{productId} - 없거나 삭제된 상품이면 404와 40401을 반환한다")
	void getProductNotFound() throws Exception {
		given(productService.getProduct(999)).willThrow(new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));

		mockMvc.perform(get("/api/v1/products/999"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value(40401))
			.andExpect(jsonPath("$.message").value("상품을 찾을 수 없습니다."))
			.andExpect(jsonPath("$.content").value(nullValue()));
	}

	@Test
	@DisplayName("허용된 프런트엔드 주소에서 /api/v1/products 로의 CORS 요청을 허용한다")
	void corsAllowedOrigin() throws Exception {
		mockMvc.perform(options("/api/v1/products")
				.header(HttpHeaders.ORIGIN, "http://localhost:3000")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
	}

	@Test
	@DisplayName("허용되지 않은 주소에서의 CORS 요청은 거부한다")
	void corsDisallowedOrigin() throws Exception {
		mockMvc.perform(options("/api/v1/products")
				.header(HttpHeaders.ORIGIN, "http://evil.example.com")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isForbidden());
	}
}
