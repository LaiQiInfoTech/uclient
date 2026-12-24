package cn.firco.uclient.value.ipdeep;

import java.util.List;

public record IpdeepOrderPage(int currentPage, int itemsPerPage, long totalItems, List<IpdeepStaticOrder> items) {
    public IpdeepOrderPage {
        items = List.copyOf(items);
    }
}
