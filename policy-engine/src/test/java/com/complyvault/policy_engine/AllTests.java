package com.complyvault.policy_engine;

import org.junit.platform.suite.api.IncludeClassNamePatterns;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.ExcludeClassNamePatterns;

/**
 * JUnit 5 Suite that runs all unit tests in the test tree.
 *
 * It scans the specified packages for classes whose names match
 * common test naming conventions (…Test, …Tests).
 */
@Suite
@SelectPackages({
        "com.complyvault.policy_engine"
})
@IncludeClassNamePatterns({"^.*Test$", "^.*Tests$"})
@ExcludeClassNamePatterns({"^AllTests$"})
public class AllTests {
    // No code needed. Annotations define the suite.
}
