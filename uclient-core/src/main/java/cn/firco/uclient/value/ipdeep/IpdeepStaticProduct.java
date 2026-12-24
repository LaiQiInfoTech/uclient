package cn.firco.uclient.value.ipdeep;

import java.math.BigDecimal;

public record IpdeepStaticProduct(String id, String name, String areaCode, String areaName, String countryCode,
                                  String countryName, String cityCode, String cityName, BigDecimal price,
                                  String protocol, int sellLimit) {
}
