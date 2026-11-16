
package am.teamtv.driver;

import am.teamtv.config.TestConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

public final class AppStateManager {

    private static final Logger log =
            LoggerFactory.getLogger(AppStateManager.class);

    private AppStateManager() {
    }

    public static void resetAppState() {

        String udid = TestConfig.appiumUdid();
        String appPackage = TestConfig.appiumAppPackage();

        log.info("Clearing app data for {}", appPackage);

        ProcessBuilder builder = new ProcessBuilder(
                "adb",
                "-s", udid,
                "shell",
                "pm", "clear", appPackage
        );

        builder.redirectErrorStream(true);

        try {
            Process process = builder.start();

            boolean finished = process.waitFor(
                    30, TimeUnit.SECONDS
            );

            if (!finished) {
                process.destroyForcibly();
                throw new IllegalStateException(
                        "ADB app reset timed out"
                );
            }

            String output = new String(
                    process.getInputStream().readAllBytes()
            ).trim();

            if (process.exitValue() != 0
                    || !output.contains("Success")) {

                throw new IllegalStateException(
                        "Failed to clear app data: " + output
                );
            }

            log.info("Application data cleared successfully");

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not execute ADB", e
            );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "App reset interrupted", e
            );
        }
    }
}
