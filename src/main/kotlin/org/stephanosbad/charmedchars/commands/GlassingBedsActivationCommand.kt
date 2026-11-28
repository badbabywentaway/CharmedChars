package org.stephanosbad.charmedchars.commands

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.stephanosbad.charmedchars.listeners.OperatorActivationListener

/**
 * Lets a player check their own Glassing Beds activation status for the
 * current Nether visit - separate from [GlassingBedsCommand], whose
 * `status` subcommand reports the server-wide feature toggle, not any
 * player's personal operator-block activation.
 */
class GlassingBedsActivationCommand : CommandExecutor {

    override fun onCommand(
        sender: CommandSender,
        command: Command,
        label: String,
        args: Array<out String>
    ): Boolean {
        val player = sender as? Player ?: run {
            sender.sendMessage(
                Component.text("Only players have a Glassing Beds activation status.")
                    .color(NamedTextColor.RED)
            )
            return true
        }

        if (OperatorActivationListener.isPlayerActivated(player)) {
            player.sendMessage(
                Component.text("✦ Glassing Beds is ACTIVATED for your current Nether visit.")
                    .color(NamedTextColor.GREEN)
            )
        } else {
            player.sendMessage(
                Component.text("Glassing Beds is NOT activated.")
                    .color(NamedTextColor.RED)
            )
            player.sendMessage(
                Component.text("Hit 4 different operator blocks (+−×÷) of the same color")
                    .color(NamedTextColor.GRAY)
            )
            player.sendMessage(
                Component.text("with a gold/pyrite tool to activate.")
                    .color(NamedTextColor.GRAY)
            )
        }
        return true
    }
}
