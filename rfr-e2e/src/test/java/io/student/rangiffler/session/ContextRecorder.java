package io.student.rangiffler.session;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Tracing;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.student.rangiffler.config.Config;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.TestAbortedException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ContextRecorder {

  private static final Path TRACES = Path.of("build", "traces");

  private final BrowserContext browserContext;
  private final String session;

  public ContextRecorder(BrowserContext browserContext) {
    this(browserContext, "");
  }

  public ContextRecorder(BrowserContext browserContext, String session) {
    this.browserContext = browserContext;
    this.session = session;
  }

  public void applyTimeouts() {
    browserContext.setDefaultTimeout(Config.actionTimeoutMs());
    browserContext.setDefaultNavigationTimeout(Config.navigationTimeoutMs());
  }

  public void startTrace() {
    browserContext.tracing().start(
        new Tracing.StartOptions().setScreenshots(true).setSnapshots(true).setSources(true));
  }

  public void attachScreenshot(ExtensionContext context, Page page) {
    if (context.getExecutionException().isPresent()) {
      Allure.attachment(title("Screenshot on failure"), "image/png",
          new ByteArrayInputStream(
              page.screenshot(new Page.ScreenshotOptions().setFullPage(true))),
          AttachmentOptions.withFileExtension("png"));
    }
  }

  public void stopTrace(ExtensionContext context) throws IOException {
    Tracing tracing = browserContext.tracing();
    if (context.getExecutionException()
        .filter(e -> !(e instanceof TestAbortedException))
        .isEmpty()) {
      tracing.stop();
      return;
    }
    Path trace = TRACES.resolve(context.getRequiredTestClass().getName())
        .resolve(context.getRequiredTestMethod().getName())
        .resolve(session)
        .resolve("trace.zip");
    Files.createDirectories(trace.getParent());
    tracing.stop(new Tracing.StopOptions().setPath(trace));
    try (InputStream content = Files.newInputStream(trace)) {
      Allure.attachment(title("trace.zip"), "application/zip", content,
          AttachmentOptions.withFileExtension("zip"));
    }
  }

  private String title(String artifact) {
    return session.isEmpty() ? artifact : artifact + " of " + session;
  }
}
