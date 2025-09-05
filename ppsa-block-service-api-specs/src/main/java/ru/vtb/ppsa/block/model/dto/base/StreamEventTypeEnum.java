package ru.vtb.ppsa.block.model.dto.base;

public enum StreamEventTypeEnum {
    OPENPRODUCT,
    CHANGEPRODUCT,
    TRANSACTION,
    RESTRICTION,
    DKKFM,
    DEDUPLICATION,
    CLOSE,
    GRPC_STREAMING;
}
