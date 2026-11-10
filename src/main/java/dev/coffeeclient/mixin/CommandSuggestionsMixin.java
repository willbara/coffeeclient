package dev.coffeeclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.CommandDispatcher;
import dev.coffeeclient.command.Commands;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Chat commands in the chat box: a line that starts with the command prefix is parsed with the client's
 * own dispatcher, so vanilla's suggestion list, argument colours and error text work for it.
 */
@Mixin(CommandSuggestions.class)
abstract class CommandSuggestionsMixin {
	@Shadow
	@Final
	private EditBox input;

	@Shadow
	@Final
	private boolean commandsOnly;

	/** Not in command blocks: their text is always a server command. */
	@Unique
	private boolean coffeeclient$own() {
		return !commandsOnly && Commands.owns(input.getValue());
	}

	/** Vanilla treats a leading "/" as "this is a command" and skips it; the prefix gets the same treatment. */
	@ModifyExpressionValue(method = "updateCommandInfo", at = @At(value = "INVOKE", target = "Lcom/mojang/brigadier/StringReader;peek()C"))
	private char coffeeclient$prefixStartsACommand(char original) {
		return coffeeclient$own() ? '/' : original;
	}

	@WrapOperation(method = {"updateCommandInfo", "fillNodeUsage"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;getCommands()Lcom/mojang/brigadier/CommandDispatcher;"))
	private CommandDispatcher<ClientSuggestionProvider> coffeeclient$ownDispatcher(ClientPacketListener listener,
		Operation<CommandDispatcher<ClientSuggestionProvider>> original) {
		return coffeeclient$own() ? Commands.dispatcher() : original.call(listener);
	}

	/** A server that forbids this account its commands does not forbid the client's own. */
	@ModifyReturnValue(method = "hasAllowedInput", at = @At("RETURN"))
	private boolean coffeeclient$ownCommandsAlwaysAllowed(boolean original) {
		return original || coffeeclient$own();
	}
}
