package com.lightmall.common.id;

import lombok.extern.slf4j.Slf4j;

/**
 * 雪花算法 ID 生成器
 *
 * <p>结构(64 位):
 * <pre>
 *  0 | 00000000000000000000000000000000000000000 | 0000000000 | 000000000000
 * 符号 |              41 位时间戳(ms)             | 10位机器ID |  12位序列号
 * </pre>
 * </p>
 *
 * <p>可用约 69 年(从 2024-01-01 起算),单机每毫秒 4096 个 ID,分布式下 1024 台机器。</p>
 */
@Slf4j
public class SnowflakeIdWorker {

    /** 起始时间戳(2024-01-01 00:00:00 UTC) */
    private static final long TWEPOCH = 1704067200000L;

    /** 机器 ID 位数 */
    private static final long WORKER_ID_BITS = 10L;

    /** 最大机器 ID (1023) */
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);

    /** 序列号位数 */
    private static final long SEQUENCE_BITS = 12L;

    /** 机器 ID 左移位数 */
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;

    /** 时间戳左移位数 */
    private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;

    /** 序列号掩码 (4095) */
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);

    private final long workerId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    public SnowflakeIdWorker(long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                    String.format("workerId 必须在 0~%d 之间,当前:%d", MAX_WORKER_ID, workerId));
        }
        this.workerId = workerId;
        log.info("[Snowflake] 初始化完成 workerId={}", workerId);
    }

    /**
     * 生成下一个 ID(线程安全)
     */
    public synchronized long nextId() {
        long timestamp = System.currentTimeMillis();

        // 时钟回拨检查
        if (timestamp < lastTimestamp) {
            long offset = lastTimestamp - timestamp;
            if (offset <= 5) {
                // 回拨 5ms 内等待
                try { Thread.sleep(offset); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
                timestamp = System.currentTimeMillis();
                if (timestamp < lastTimestamp) {
                    throw new IllegalStateException("时钟回拨超过 5ms,拒绝生成 ID");
                }
            } else {
                throw new IllegalStateException("时钟回拨 " + offset + "ms,拒绝生成 ID");
            }
        }

        if (timestamp == lastTimestamp) {
            // 同一毫秒内序列号自增
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                // 序列号耗尽,等待下一毫秒
                timestamp = tilNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        return ((timestamp - TWEPOCH) << TIMESTAMP_LEFT_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 生成下一个 ID(字符串形式,便于前端 JS 处理大数)
     */
    public String nextIdStr() {
        return String.valueOf(nextId());
    }

    private long tilNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
