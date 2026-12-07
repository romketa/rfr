package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.student.rangiffler.session.ContextRecorder;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.io.IOException;

public class TraceExtension implements BeforeEachCallback, AfterTestExecutionCallback {

  @Override
  public void beforeEach(ExtensionContext context) {
    recorder(context).startTrace();
  }

  @Override
  public void afterTestExecution(ExtensionContext context) throws IOException {
    recorder(context).stopTrace(context);
  }

  private static ContextRecorder recorder(ExtensionContext context) {
    return new ContextRecorder(BrowserContextExtension.getOrCreateBrowserContext(context));
  }
}
