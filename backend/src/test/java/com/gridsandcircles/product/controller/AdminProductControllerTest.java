package com.gridsandcircles.product.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.dto.AdminProductResponse;
import com.gridsandcircles.product.dto.ProductCreateRequest;
import com.gridsandcircles.product.dto.ProductResponse;
import com.gridsandcircles.product.dto.ProductUpdateRequest;
import com.gridsandcircles.product.service.ProductService;

@WebMvcTest(AdminProductController.class)
@ActiveProfiles("test")
class AdminProductControllerTest {

	private static final String URL = "/api/v1/admin/products";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ProductService productService;

	@Test
	@DisplayName("GET /api/v1/admin/products - 삭제된 상품을 포함한 목록을 삭제 여부·생성 시각과 함께 반환한다")
	void getProducts() throws Exception {
		LocalDateTime createdAt = LocalDateTime.of(2026, 11, 26, 13, 30, 0);
		given(productService.getAdminProducts(null)).willReturn(List.of(
			new AdminProductResponse(1, "Columbia Nariño", 5000, "콜롬비아 원두", null, false, createdAt, createdAt),
			new AdminProductResponse(2, "Brazil Serra", 6000, null, null, true, createdAt, createdAt)
		));

		mockMvc.perform(get(URL))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.length()").value(2))
			.andExpect(jsonPath("$.content[0].productId").value(1))
			.andExpect(jsonPath("$.content[0].name").value("Columbia Nariño"))
			.andExpect(jsonPath("$.content[0].price").value(5000))
			.andExpect(jsonPath("$.content[0].isDeleted").value(false))
			.andExpect(jsonPath("$.content[1].isDeleted").value(true))
			.andExpect(jsonPath("$.content[0].createdAt").exists())
			.andExpect(jsonPath("$.content[0].updatedAt").exists());
	}

	@ParameterizedTest
	@ValueSource(booleans = {true, false})
	@DisplayName("GET /api/v1/admin/products?isDeleted= - 삭제 여부 필터를 서비스에 전달한다")
	void getProductsFilteredByIsDeleted(boolean isDeleted) throws Exception {
		LocalDateTime createdAt = LocalDateTime.of(2026, 11, 26, 13, 30, 0);
		given(productService.getAdminProducts(isDeleted)).willReturn(List.of(
			new AdminProductResponse(1, "Columbia Nariño", 5000, null, null, isDeleted, createdAt, createdAt)
		));

		mockMvc.perform(get(URL).param("isDeleted", String.valueOf(isDeleted)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content.length()").value(1))
			.andExpect(jsonPath("$.content[0].isDeleted").value(isDeleted));
		then(productService).should().getAdminProducts(isDeleted);
	}

	@Test
	@DisplayName("isDeleted가 true/false가 아니면 400과 40001을 반환하고 서비스를 호출하지 않는다")
	void getProductsInvalidIsDeleted() throws Exception {
		mockMvc.perform(get(URL).param("isDeleted", "abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001))
			.andExpect(jsonPath("$.content").value(nullValue()));
		then(productService).should(never()).getAdminProducts(any());
	}

	@Test
	@DisplayName("POST /api/v1/admin/products - 상품을 등록하면 201과 생성된 상품을 반환한다")
	void createProduct() throws Exception {
		given(productService.createProduct(any(ProductCreateRequest.class)))
			.willReturn(new ProductResponse(5, "Kenya AA", 8000, "케냐 원두", "https://example.com/5.png"));

		mockMvc.perform(post(URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name": "Kenya AA", "price": 8000, "description": "케냐 원두",
					 "imageUrl": "https://example.com/5.png"}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.productId").value(5))
			.andExpect(jsonPath("$.content.name").value("Kenya AA"))
			.andExpect(jsonPath("$.content.price").value(8000))
			.andExpect(jsonPath("$.content.description").value("케냐 원두"))
			.andExpect(jsonPath("$.content.imageUrl").value("https://example.com/5.png"));
	}

	@Test
	@DisplayName("가격이 없으면 400과 40001을 반환하고 서비스를 호출하지 않는다")
	void createProductWithoutPrice() throws Exception {
		mockMvc.perform(post(URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Kenya AA\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001))
			.andExpect(jsonPath("$.message").value("price: 상품 가격을 입력해 주세요."))
			.andExpect(jsonPath("$.content").value(nullValue()));
		then(productService).should(never()).createProduct(any());
	}

	@Test
	@DisplayName("가격이 0 이하이면 400과 40004를 반환한다")
	void createProductInvalidPrice() throws Exception {
		given(productService.createProduct(any(ProductCreateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.INVALID_PRICE));

		mockMvc.perform(post(URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Kenya AA\", \"price\": 0}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40004))
			.andExpect(jsonPath("$.message").value("상품 가격은 0보다 커야 합니다."));
	}

	@Test
	@DisplayName("상품명이 비어 있으면 400과 40001을 반환한다")
	void createProductBlankName() throws Exception {
		given(productService.createProduct(any(ProductCreateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.INVALID_REQUEST, "상품명을 입력해 주세요."));

		mockMvc.perform(post(URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \" \", \"price\": 8000}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001))
			.andExpect(jsonPath("$.message").value("상품명을 입력해 주세요."));
	}

	@Test
	@DisplayName("이미지 URL이 http:// 또는 https://로 시작하지 않으면 400과 40001을 반환한다")
	void createProductInvalidImageUrl() throws Exception {
		given(productService.createProduct(any(ProductCreateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.INVALID_REQUEST, "이미지 주소는 http:// 또는 https://로 시작해야 합니다."));

		mockMvc.perform(post(URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Kenya AA\", \"price\": 8000, \"imageUrl\": \"coffee.png\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001))
			.andExpect(jsonPath("$.message").value("이미지 주소는 http:// 또는 https://로 시작해야 합니다."));
	}

	@Test
	@DisplayName("요청 본문이 올바른 JSON이 아니면 400과 40001을 반환한다")
	void createProductMalformedJson() throws Exception {
		mockMvc.perform(post(URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Kenya AA\", \"price\": \"abc\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001));
		then(productService).should(never()).createProduct(any());
	}

	@Test
	@DisplayName("허용된 프런트엔드 주소에서 관리자 상품 API로의 CORS 요청을 허용한다")
	void corsAllowedOrigin() throws Exception {
		mockMvc.perform(options(URL)
				.header(HttpHeaders.ORIGIN, "http://localhost:3000")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
	}

	@Test
	@DisplayName("DELETE /api/v1/admin/products/{productId} - 상품을 삭제하면 200과 빈 content를 반환한다")
	void deleteProduct() throws Exception {
		mockMvc.perform(delete(URL + "/1"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content").value(nullValue()));
		then(productService).should().deleteProduct(1);
	}

	@Test
	@DisplayName("DELETE /api/v1/admin/products/{productId} - 없거나 이미 삭제된 상품이면 404와 40401을 반환한다")
	void deleteProductNotFound() throws Exception {
		willThrow(new BusinessException(ErrorCode.PRODUCT_NOT_FOUND)).given(productService).deleteProduct(999);

		mockMvc.perform(delete(URL + "/999"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value(40401))
			.andExpect(jsonPath("$.message").value("상품을 찾을 수 없습니다."))
			.andExpect(jsonPath("$.content").value(nullValue()));
	}

	@Test
	@DisplayName("허용된 프런트엔드 주소에서 상품 삭제 CORS 요청을 허용한다")
	void corsAllowedOriginForDelete() throws Exception {
		mockMvc.perform(options(URL + "/1")
				.header(HttpHeaders.ORIGIN, "http://localhost:3000")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "DELETE"))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
	}

	@Test
	@DisplayName("PUT /api/v1/admin/products/{productId} - 상품을 수정하면 200과 수정된 상품을 반환한다")
	void updateProduct() throws Exception {
		given(productService.updateProduct(eq(1), any(ProductUpdateRequest.class)))
			.willReturn(new ProductResponse(1, "Columbia Huila", 5500, "콜롬비아 원두", null));

		mockMvc.perform(put(URL + "/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Columbia Huila\", \"price\": 5500, \"description\": \"콜롬비아 원두\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.productId").value(1))
			.andExpect(jsonPath("$.content.name").value("Columbia Huila"))
			.andExpect(jsonPath("$.content.price").value(5500))
			.andExpect(jsonPath("$.content.imageUrl").value(nullValue()));
	}

	@Test
	@DisplayName("상품 수정 시 가격이 없으면 400과 40001을 반환하고 서비스를 호출하지 않는다")
	void updateProductWithoutPrice() throws Exception {
		mockMvc.perform(put(URL + "/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Columbia Huila\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001))
			.andExpect(jsonPath("$.message").value("price: 상품 가격을 입력해 주세요."));
		then(productService).should(never()).updateProduct(any(), any());
	}

	@Test
	@DisplayName("없는 상품을 수정하면 404와 40401을 반환한다")
	void updateProductNotFound() throws Exception {
		given(productService.updateProduct(eq(999), any(ProductUpdateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));

		mockMvc.perform(put(URL + "/999")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Columbia Huila\", \"price\": 5500}"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value(40401));
	}

	@Test
	@DisplayName("삭제된 상품을 수정하면 409와 40901을 반환한다")
	void updateDeletedProduct() throws Exception {
		given(productService.updateProduct(eq(1), any(ProductUpdateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.PRODUCT_DELETED));

		mockMvc.perform(put(URL + "/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Columbia Huila\", \"price\": 5500}"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value(40901))
			.andExpect(jsonPath("$.message").value("삭제된 상품입니다."));
	}

	@Test
	@DisplayName("상품 수정 시 가격이 0 이하이면 400과 40004를 반환한다")
	void updateProductInvalidPrice() throws Exception {
		given(productService.updateProduct(eq(1), any(ProductUpdateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.INVALID_PRICE));

		mockMvc.perform(put(URL + "/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Columbia Huila\", \"price\": 0}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40004));
	}

	@Test
	@DisplayName("허용된 프런트엔드 주소에서 상품 수정 CORS 요청을 허용한다")
	void corsAllowedOriginForPut() throws Exception {
		mockMvc.perform(options(URL + "/1")
				.header(HttpHeaders.ORIGIN, "http://localhost:3000")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT"))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
	}
}
