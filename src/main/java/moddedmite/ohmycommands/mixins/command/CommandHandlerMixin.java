package moddedmite.ohmycommands.mixins.command;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import moddedmite.ohmycommands.command.CommandExperience;
import net.minecraft.CommandHandler;
import net.minecraft.ICommand;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Set;

@Mixin(CommandHandler.class)
public class CommandHandlerMixin {

    @Shadow
    @Final
    private Map<String, ICommand> commandMap;

    @Shadow
    @Final
    private Set<ICommand> commandSet;

    @ModifyExpressionValue(method = "executeCommand", at = @At(value = "INVOKE", target = "Lnet/minecraft/Minecraft;inDevMode()Z", ordinal = 8))
    private boolean soften(boolean original) {
        return true;
    }

    @ModifyExpressionValue(method = "executeCommand", at = @At(value = "INVOKE", target = "Ljava/lang/String;startsWith(Ljava/lang/String;)Z"), slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=xp "), to = @At(value = "CONSTANT", args = "stringValue=day ")))
    private boolean useRegisteredExperienceCommand(boolean original) {
        // Arguments use the modern dispatcher; bare /xp keeps MITE's total-experience query.
        return false;
    }

    @Inject(method = "registerCommand", at = @At("HEAD"))
    private void replaceNativeExperienceCommand(ICommand par1ICommand, CallbackInfoReturnable<ICommand> cir) {
        if (par1ICommand instanceof CommandExperience) {
            // Remove the disabled native command from the help list when replacing it.
            ICommand previous = commandMap.remove("xp");
            if (previous != null) {
                commandSet.remove(previous);
            }
        }
    }
}
