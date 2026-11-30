package com.gridsandcircles.order.entity;

import com.gridsandcircles.product.entity.Product;

public record OrderLine(Product product, int quantity) {
}
