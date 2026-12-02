package com.gridsandcircles.admin.repository;

import java.time.LocalDate;

public interface DailySalesProjection {

	LocalDate getSalesDate();

	Long getSales();

	Long getOrderCount();
}
