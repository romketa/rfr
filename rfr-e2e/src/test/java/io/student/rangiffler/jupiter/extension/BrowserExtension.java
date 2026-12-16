package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.assertions.PlaywrightAssertions;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import com.microsoft.playwright.impl.junit.PageExtension;
import io.student.rangiffler.config.Config;
import io.student.rangiffler.session.ContextRecorder;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public class BrowserExtension implements BeforeEachCallback, AfterEachCallback {

  static {
    PlaywrightAssertions.setDefaultAssertionTimeout(Config.actionTimeoutMs());
  }

  @Override
  public void beforeEach(ExtensionContext context) {
    recorder(context).applyTimeouts();
  }

  @Override
  public void afterEach(ExtensionContext context) {
    recorder(context).attachScreenshot(context.getExecutionException(),
        PageExtension.getOrCreatePage(context));
  }

  private static ContextRecorder recorder(ExtensionContext context) {
    return new ContextRecorder(BrowserContextExtension.getOrCreateBrowserContext(context));
  }
}
