package com.windanesz.sisyphus.worldgen.cave;

import javax.annotation.Nullable;

// Added to Chunk by MixinChunk
public interface CaveColumnsHolder {

    @Nullable
    CaveColumns sisyphus$getCaveColumns();

    void sisyphus$setCaveColumns(@Nullable CaveColumns columns);
}
