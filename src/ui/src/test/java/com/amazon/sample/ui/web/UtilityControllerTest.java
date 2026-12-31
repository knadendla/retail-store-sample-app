/*
 * Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
 * SPDX-License-Identifier: MIT-0
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this
 * software and associated documentation files (the "Software"), to deal in the Software,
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

package com.amazon.sample.ui.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class UtilityControllerTest {

  private static final Pattern SHOWDOWN_SCRIPT_TAG = Pattern.compile(
    "<script[^>]*cdnjs\\.cloudflare\\.com/ajax/libs/showdown/2\\.1\\.0/showdown\\.min\\.js[^>]*>",
    Pattern.DOTALL
  );

  @Test
  void statusHeaders_preservesAllValues() {
    UtilityController controller = new UtilityController(null);
    HttpHeaders headers = new HttpHeaders();
    headers.add("X-Example", "first");
    headers.add("X-Example", "second");

    var response = controller.statusHeaders(headers);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isEqualTo(
      Map.of("X-Example", List.of("first", "second"))
    );
  }

  @Test
  void statusHeaders_returnsEmptyMapForEmptyHeaders() {
    UtilityController controller = new UtilityController(null);

    var response = controller.statusHeaders(HttpHeaders.EMPTY);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isEmpty();
  }

  @Test
  void echo_returnsPlainTextAndNosniffForUserInput() {
    UtilityController controller = new UtilityController(null);
    String payload = "<script>alert('xss')</script>";

    ResponseEntity<String> response = controller.echo(payload);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getHeaders().getContentType()).isEqualTo(
      MediaType.TEXT_PLAIN
    );
    assertThat(
      response.getHeaders().getFirst("X-Content-Type-Options")
    ).isEqualTo("nosniff");
    assertThat(response.getBody()).isEqualTo(payload);
  }

  @Test
  void storeAndRead_roundTripValidPayload(@TempDir Path tempDir) {
    UtilityController controller = new UtilityController(null, tempDir);
    String payload = "{\"item\":\"watch\"}";
    String expectedHash = String.valueOf(Math.abs(payload.hashCode()));

    ResponseEntity<String> storeResponse = controller.store(payload);
    assertThat(storeResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(storeResponse.getBody()).isEqualTo(
      "{\"hash\": \"" + expectedHash + "\"}"
    );

    ResponseEntity<String> readResponse = controller.read(expectedHash);
    assertThat(readResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(readResponse.getBody()).isEqualTo(payload);
  }

  @Test
  void store_errorDoesNotExposeExceptionDetails(@TempDir Path tempDir)
    throws Exception {
    Path regularFile = Files.createFile(tempDir.resolve("not-a-directory"));
    UtilityController controller = new UtilityController(null, regularFile);

    ResponseEntity<String> response = controller.store("{\"a\":1}");

    assertThat(response.getStatusCode()).isEqualTo(
      HttpStatus.INTERNAL_SERVER_ERROR
    );
    assertThat(response.getBody()).isEqualTo("Error writing file");
    assertThat(response.getBody()).doesNotContain(regularFile.toString());
    assertThat(response.getBody()).doesNotContain("Not a directory");
  }

  @Test
  void read_missingFileDoesNotExposeExceptionDetails(@TempDir Path tempDir) {
    UtilityController controller = new UtilityController(null, tempDir);

    ResponseEntity<String> response = controller.read("999999");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).isEqualTo("File not found");
    assertThat(response.getBody()).doesNotContain(tempDir.toString());
    assertThat(response.getBody()).doesNotContain("999999.json");
  }

  @Test
  void read_rejectsNonNumericHash(@TempDir Path tempDir) {
    UtilityController controller = new UtilityController(null, tempDir);

    ResponseEntity<String> response = controller.read("../etc/passwd");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody()).isEqualTo("Invalid hash format");
  }

  @Test
  void rootTemplate_showdownCdnScriptHasSriIntegrityAndCrossorigin()
    throws Exception {
    ClassPathResource resource = new ClassPathResource(
      "templates/fragments/root.html"
    );
    String html = resource.getContentAsString(StandardCharsets.UTF_8);

    var matcher = SHOWDOWN_SCRIPT_TAG.matcher(html);
    assertThat(matcher.find()).isTrue();
    String scriptTag = matcher.group();
    assertThat(scriptTag).contains("integrity=\"sha512-");
    assertThat(scriptTag).contains("crossorigin=\"anonymous\"");
  }
}
