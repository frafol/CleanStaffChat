package it.frafol.cleanstaffchat.velocity.objects;

import it.frafol.cleanstaffchat.velocity.enums.VelocityDiscordConfig;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;

import javax.security.auth.login.LoginException;

public class JdaBuilder {

    private JDA jda;

    public JDA JdaWorker() {
        return jda;
    }

    public JDA getJda() throws LoginException {
        return JdaWorker();
    }

    /**
     * Starts JDA.
     *
     * @return false when the token is missing or JDA refused to start; in that
     *         case {@link #JdaWorker()} stays null and the plugin runs without Discord
     */
    public boolean startJDA() {
        final String token = VelocityDiscordConfig.DISCORD_TOKEN.get(String.class);
        if (token == null || token.isBlank()) {
            jda = null;
            return false;
        }
        try {
            jda = JDABuilder.createDefault(token.trim()).enableIntents(GatewayIntent.MESSAGE_CONTENT).build();
            return true;
        } catch (Exception exception) {
            jda = null;
            return false;
        }
    }

    public void shutdown() {
        if (jda != null) jda.shutdownNow();
        jda = null;
    }
}
