package com.windanesz.sisyphus.entity.living;

public interface TradeOffer {

    void sisyphus$resetUses();

    int sisyphus$getXp();

    void sisyphus$setXp(int xp);

    float sisyphus$getPriceMultiplier();

    void sisyphus$setPriceMultiplier(float multiplier);

    int sisyphus$getDemand();

    void sisyphus$setDemand(int demand);

    int sisyphus$getSpecialPriceDiff();

    void sisyphus$setSpecialPriceDiff(int diff);

    /**
     * The first cost's count before demand and reputation, or 0 if the offer was never given one.
     */
    int sisyphus$getBaseCount();

    void sisyphus$setBaseCount(int count);
}
