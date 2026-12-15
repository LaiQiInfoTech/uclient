package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverMailNotify;
import dev.w0fv1.uclient.value.UserverPaymentNotify;
import dev.w0fv1.uclient.value.UserverThreadNotify;
import dev.w0fv1.uclient.value.UserverUserUpdate;
import dev.w0fv1.uclient.value.UserverWalletTransferRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class UserverSiteCallbackRegistry {
    private final java.util.Map<String, Function<tools.jackson.databind.JsonNode, Result<Void>>> events = new java.util.LinkedHashMap<>();
    private Function<dev.w0fv1.uclient.value.UserverRefund, Result<Void>> refund;

    public <T> void event(String name, Class<T> payload, Function<T, Result<Void>> handler) {
        if (!name.matches("[a-z][a-z0-9-]*") ||
                java.util.Set.of("payment", "refund", "user-update", "thread", "mail", "wallet-transfer").contains(name)) {
            throw new IllegalArgumentException("Invalid custom event name: " + name);
        }
        if (events.putIfAbsent(name, data -> handler.apply(tools.jackson.databind.json.JsonMapper.shared().treeToValue(data, payload))) != null) {
            throw new IllegalStateException("Event already configured: " + name);
        }
    }

    boolean supportsEvent(String name) {
        return events.containsKey(name);
    }

    Result<Void> handleEvent(String name, tools.jackson.databind.JsonNode data) {
        return events.get(name).apply(data);
    }
    private Function<UserverPaymentNotify, Result<Void>> payment;

    public void refund(Function<dev.w0fv1.uclient.value.UserverRefund, Result<Void>> handler) {
        if (refund != null) throw new IllegalStateException("refund callback is already configured");
        refund = Objects.requireNonNull(handler);
    }

    Result<Void> handleRefund(dev.w0fv1.uclient.value.UserverRefund notify) {
        return refund == null ? Result.fail("refund callback is not configured") : refund.apply(notify);
    }
    private Function<UserverUserUpdate, Result<Void>> userUpdate;
    private Function<UserverMailNotify, Result<Void>> mail;
    private Function<UserverWalletTransferRequest, Result<Void>> walletTransfer;
    private final List<Function<UserverThreadNotify, Result<Void>>> thread = new ArrayList<>();

    public void payment(Function<UserverPaymentNotify, Result<Void>> handler) {
        if (payment != null) {
            throw new IllegalStateException("payment callback is already configured");
        }
        payment = Objects.requireNonNull(handler, "payment handler is required");
    }

    public void userUpdate(Function<UserverUserUpdate, Result<Void>> handler) {
        if (userUpdate != null) {
            throw new IllegalStateException("user-update callback is already configured");
        }
        userUpdate = Objects.requireNonNull(handler, "user-update handler is required");
    }

    public void thread(Function<UserverThreadNotify, Result<Void>> handler) {
        thread.add(Objects.requireNonNull(handler, "thread handler is required"));
    }

    public void mail(Function<UserverMailNotify, Result<Void>> handler) {
        if (mail != null) {
            throw new IllegalStateException("mail callback is already configured");
        }
        mail = Objects.requireNonNull(handler, "mail handler is required");
    }

    public void walletTransfer(Function<UserverWalletTransferRequest, Result<Void>> handler) {
        if (walletTransfer != null) {
            throw new IllegalStateException("wallet-transfer callback is already configured");
        }
        walletTransfer = Objects.requireNonNull(handler, "wallet-transfer handler is required");
    }

    boolean supportsPayment() {
        return payment != null;
    }

    boolean supportsThread() {
        return !thread.isEmpty();
    }

    boolean supportsMail() {
        return mail != null;
    }

    boolean supportsWalletTransfer() {
        return walletTransfer != null;
    }

    Result<Void> handlePayment(UserverPaymentNotify notify) {
        return payment.apply(notify);
    }

    Result<Void> handleUserUpdate(UserverUserUpdate notify) {
        return userUpdate == null ? Result.success() : userUpdate.apply(notify);
    }

    Result<Void> handleThread(UserverThreadNotify notify) {
        for (Function<UserverThreadNotify, Result<Void>> handler : thread) {
            Result<Void> result = handler.apply(notify);
            if (result.isFailed()) {
                return result;
            }
        }
        return Result.success();
    }

    Result<Void> handleMail(UserverMailNotify notify) {
        return mail.apply(notify);
    }

    Result<Void> handleWalletTransfer(UserverWalletTransferRequest notify) {
        return walletTransfer.apply(notify);
    }
}
