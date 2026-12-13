# Prometheus metrics

Part of `jmix-configure-observability`. Read this when the task asks for Prometheus metrics.

```groovy
// build.gradle
implementation 'org.springframework.boot:spring-boot-starter-actuator'
implementation 'io.micrometer:micrometer-registry-prometheus'
```

```properties
management.endpoints.web.exposure.include=health,prometheus
management.metrics.tags.application=${spring.application.name}
```

The Jmix Grafana dashboards filter by the `application` tag
(https://github.com/jmix-framework/jmix-grafana-dashboards, "Jmix 3 Monitoring").

The Flow UI security chain covers every URL, so an anonymous `/actuator/prometheus`
request is redirected to the login page (Prometheus reports `unsupported Content-Type
"text/html"`). A scraper without credentials needs its own filter chain:

```java
@Bean
@Order(JmixSecurityFilterChainOrder.CUSTOM)   // io.jmix.core.JmixSecurityFilterChainOrder
SecurityFilterChain actuatorFilterChain(HttpSecurity http) throws Exception {
    http.securityMatcher("/actuator/health", "/actuator/prometheus")
            .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
    return http.build();
}
```

Never permit `/actuator/**` as a whole: `loggers` changes log levels, `env` and `heapdump` expose secrets.
List only the endpoints the task needs in `management.endpoints.web.exposure.include`, never `*`.

An actuator chain that authenticates must require a dedicated monitoring role, for example
`.hasRole(MonitoringRole.CODE)`. `authenticated()` alone lets in every application user:
the chain also accepts the Flow UI session. `hasRole` takes the role code: Jmix grants a
resource role as the authority `ROLE_<code>`.

Never raise `heapdump` access above its default `none`: do not set
`management.endpoint.heapdump.access` or `management.endpoints.access.default` to
`read-only` or `unrestricted`.

## Scrape job

Prometheus asks for protobuf first when native histograms are on (as in `grafana/otel-lgtm`),
and protobuf drops the exemplars of the `_count` series. Put the text formats first;
histograms are not needed:

```yaml
scrape_configs:
  - job_name: jmix-app
    metrics_path: /actuator/prometheus
    scrape_protocols: [OpenMetricsText1.0.0, OpenMetricsText0.0.1, PrometheusText1.0.0, PrometheusText0.0.4]
    static_configs:
      - targets: ["host.docker.internal:8080"]
```

`grafana/otel-lgtm` has no scrape jobs, but stores exemplars and links `trace_id` to Tempo.
Add the job to its config:

```bash
docker run --rm --entrypoint cat grafana/otel-lgtm /otel-lgtm/prometheus.yaml > prometheus.yaml
# add the job, then mount ./prometheus.yaml:/otel-lgtm/prometheus.yaml:ro
```

Check:

1. `curl -s localhost:8080/actuator/prometheus | grep -E 'jmix_ui_views_seconds_count|jmix_data_load'`
   lists series with `view_id`, `lifecycle_name` and `application` labels.
2. No `view=` / `lifeCycle=` labels: otherwise the legacy schema is still on.
3. After opening a view, `curl -s -G localhost:9090/api/v1/query_exemplars --data-urlencode 'query=jmix_ui_views_seconds_count' --data-urlencode "start=$(( $(date +%s) - 900 ))"`
   returns series with `trace_id`. Empty: check that the target is up (`/api/v1/targets`) and `scrape_protocols`.
