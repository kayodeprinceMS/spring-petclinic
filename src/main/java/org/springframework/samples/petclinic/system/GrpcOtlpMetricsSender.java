package org.springframework.samples.petclinic.system;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import io.micrometer.registry.otlp.OtlpMetricsSender;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class GrpcOtlpMetricsSender implements OtlpMetricsSender {

	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);

	private final HttpClient httpClient;

	private final URI endpoint;

	GrpcOtlpMetricsSender(
			@Value("${management.otlp.metrics.export.url:${OTEL_EXPORTER_OTLP_METRICS_ENDPOINT:${OTEL_EXPORTER_OTLP_ENDPOINT:http://localhost:4318/v1/metrics}}}") String endpoint) {
		this.httpClient = HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT).build();
		this.endpoint = URI.create(endpoint);
	}

	@Override
	public void send(Request request) {
		try {
			HttpRequest httpRequest = HttpRequest.newBuilder(endpoint)
				.timeout(REQUEST_TIMEOUT)
				.header("Content-Type", "application/x-protobuf")
				.POST(HttpRequest.BodyPublishers.ofByteArray(request.getMetricsData()))
				.build();

			HttpResponse<byte[]> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofByteArray());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				throw new RuntimeException("OTLP HTTP export failed, status=" + response.statusCode());
			}
		}
		catch (Exception ex) {
			throw new RuntimeException("Failed to export metrics via OTLP HTTP", ex);
		}
	}

}
