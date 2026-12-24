package cn.firco.uclient.value;

public record UThreadMessageLikeState(long likeCount, boolean liked) {
    public static final UThreadMessageLikeState EMPTY = new UThreadMessageLikeState(0, false);
}
