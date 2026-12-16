package io.student.rangiffler.session.fixture;

import com.google.inject.Guice;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.student.rangiffler.session.ContextRecorder;
import io.student.rangiffler.session.GuestSession;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Optional;

public final class GuestSessionFixture implements SessionFixture<GuestSession> {

  private final Browser browser;
  private final Browser.NewContextOptions options;
  private final String name;
  private final int number;
  private BrowserContext browserContext;
  private ContextRecorder recorder;
  private Page page;
  private GuestSession session;

  public GuestSessionFixture(Browser browser, Browser.NewContextOptions options, String name,
      int number) {
    this.browser = browser;
    this.options = options;
    this.name = name;
    this.number = number;
  }

  @Override
  public void create() {
    if (browserContext != null) {
      throw new IllegalStateException("Session " + name + " is already created by this fixture");
    }
    browserContext = browser.newContext(options);
    recorder = new ContextRecorder(browserContext, name, number);
    recorder.applyTimeouts();
    recorder.startTrace();
    page = browserContext.newPage();
    session = Guice.createInjector(binder -> binder.bind(Page.class).toInstance(page))
        .getInstance(GuestSession.class);
  }

  @Override
  public GuestSession session() {
    if (session == null) {
      throw new IllegalStateException("Session " + name + " is used before create() was called");
    }
    return session;
  }

  @Override
  public void report(ExtensionContext context, Optional<Throwable> failure) {
    if (page != null) {
      recorder.attachScreenshot(failure, page);
      recorder.stopTrace(context, failure);
    }
  }

  @Override
  public void close() {
    if (browserContext != null) {
      browserContext.close();
    }
  }
}
