/*
 * Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
 * SPDX-License-Identifier: MIT-0
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this
 * software and associated documentation files (the "Software"), to deal in the Software
 * without restriction, including without limitation the rights to use, copy, modify,
 * merge, publish, distribute, sublicense, and/or sell copies of the Software, and to
 * permit persons to whom the Software is furnished to do so.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
 * PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
 * HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION
 * OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE
 * SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.amazon.sample.ui.config.chat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

class OpenAIChatConfigTest {

  @ParameterizedTest
  @CsvSource(
    {
      "http://localhost:8000,http://localhost:8000/v1",
      "http://localhost:8000/,http://localhost:8000/v1",
      "http://localhost:8000/v1,http://localhost:8000/v1",
      "http://localhost:8000/v1/,http://localhost:8000/v1",
      "http://localhost:8000/openai/,http://localhost:8000/openai/v1",
      "http://localhost:8000/openai/v1/,http://localhost:8000/openai/v1",
    }
  )
  void versionedBaseUrl_hasExactlyOneVersionSuffix(
    String baseUrl,
    String expected
  ) {
    assertThat(OpenAIChatConfig.versionedBaseUrl(baseUrl)).isEqualTo(expected);
  }

  @ParameterizedTest
  @NullAndEmptySource
  void versionedBaseUrl_preservesSdkFallback(String baseUrl) {
    assertThat(OpenAIChatConfig.versionedBaseUrl(baseUrl)).isEqualTo(baseUrl);
  }
}
