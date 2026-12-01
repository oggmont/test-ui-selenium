package com.oggmont.runlist.uitests.support.browser;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The test counts the requests the page sends ({@link Network#sentRequests()}): its browser starts
 * with Chrome's performance log on. Off for every other test, because chromedriver then handles
 * every network event, and a Vite dev page sends hundreds (page loads slow down a lot with
 * several browsers in parallel).
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface CountsRequests {
}
