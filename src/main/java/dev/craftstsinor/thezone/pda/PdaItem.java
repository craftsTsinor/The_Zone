package dev.craftstsinor.thezone.pda;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The PDA. Using it opens the PDA screen on the client; all data it shows comes from the server. */
public class PdaItem extends Item {
    public PdaItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            PdaClientBridge.open();
        }
        return InteractionResult.SUCCESS;
    }
}
