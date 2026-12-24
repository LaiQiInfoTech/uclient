package cn.firco.uclient.value;

import java.util.List;

public record UThreadMessageSlice(List<UThreadMessageData> messageList, String nextBefore) {
}
