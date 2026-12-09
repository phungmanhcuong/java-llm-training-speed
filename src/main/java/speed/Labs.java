package speed;

import java.util.List;
import java.util.function.Supplier;
import speed.labs.AdamLab;
import speed.labs.ChainLab;
import speed.labs.FuseLab;
import speed.labs.MatMulLab;
import speed.labs.PoolLab;
import speed.labs.SoftmaxLab;

/** The list of labs. A new lab is added here. */
final class Labs {
    static final List<Supplier<Lab>> ALL = List.of(
            () -> new MatMulLab("matmul512", 512, 512, 512),
            () -> new MatMulLab("matmul2048x576", 2048, 576, 576),
            () -> new SoftmaxLab("softmax64x4096", 64, 4096),
            () -> new SoftmaxLab("softmax512x576", 512, 576),
            () -> new AdamLab(8_000_000),
            () -> new ChainLab(786_432),
            () -> new PoolLab(65_536, 200),
            () -> new FuseLab("qkv512", 512, 576, 576, 192, 192),
            () -> new FuseLab("gateup512", 512, 576, 1536, 1536));

    private Labs() {
    }
}
