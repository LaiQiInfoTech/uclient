package dev.w0fv1.uclient.value.ipdeep;

import java.util.List;

public record IpdeepWhitelistPage(int currentPage, int itemsPerPage, long totalItems,
                                  List<IpdeepWhitelistEntry> items) {
    public IpdeepWhitelistPage {
        items = List.copyOf(items);
    }
}
