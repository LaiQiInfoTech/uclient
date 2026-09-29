package dev.w0fv1.uclient.value;

import java.util.List;

public record UThreadMessageSlice(List<UThreadMessageData> messageList, String nextBefore) {
}
