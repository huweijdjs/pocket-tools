package com.pocketlab.onemeter;

/** 根据加速度计合向量检测一次“起身/起伏”动作。纯 Java，可用合成波形测试。 */
public class RepCounter {
    private float threshold = 2.0f;
    private long refractoryMs = 550L;
    private boolean init = false;
    private boolean above = false;
    private float baseline = 0f;
    private float peak = 0f;
    private long lastCountMs = Long.MIN_VALUE / 4;
    private int count = 0;

    public void setThreshold(float threshold) {
        this.threshold = Math.max(0.5f, threshold);
    }

    public float getThreshold() {
        return threshold;
    }

    public void setRefractoryMs(long ms) {
        this.refractoryMs = Math.max(100L, ms);
    }

    public int getCount() {
        return count;
    }

    public void reset() {
        count = 0;
        above = false;
        peak = 0f;
        lastCountMs = Long.MIN_VALUE / 4;
        init = false;
        baseline = 0f;
    }

    /** 输入一帧加速度（m/s²），返回本帧是否完成一次计数。 */
    public boolean addSample(float x, float y, float z, long tMs) {
        float mag = (float) Math.sqrt(x * x + y * y + z * z);
        if (!init) {
            init = true;
            baseline = mag;
            return false;
        }
        baseline = baseline * 0.995f + mag * 0.005f;
        float signal = mag - baseline;
        if (!above) {
            if (signal > threshold) {
                above = true;
                peak = signal;
            }
        } else {
            if (signal > peak) peak = signal;
            if (signal < threshold * 0.45f) {
                above = false;
                if (tMs - lastCountMs >= refractoryMs) {
                    lastCountMs = tMs;
                    count++;
                    return true;
                }
            }
        }
        return false;
    }
}
