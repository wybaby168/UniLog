#!/usr/bin/env bash
# Compiles production sources against minimal API contracts to verify Java bytecode baselines.
set -euo pipefail
if ! javac --help 2>&1 | grep -q -- --release; then echo "JDK 17+ javac is required for offline compatibility compilation" >&2; exit 2; fi
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
CORE=/tmp/ulog-core-compile
rm -rf "$CORE" && mkdir -p "$CORE/stubs/org/slf4j" "$CORE/classes"
cat > "$CORE/stubs/org/slf4j/Logger.java" <<'EOF'
package org.slf4j; public interface Logger { boolean isTraceEnabled(); boolean isDebugEnabled(); boolean isInfoEnabled(); boolean isWarnEnabled(); boolean isErrorEnabled(); void trace(String s); void trace(String s,Throwable t); void debug(String s); void debug(String s,Throwable t); void info(String s); void info(String s,Throwable t); void warn(String s); void warn(String s,Throwable t); void error(String s); void error(String s,Throwable t); }
EOF
cat > "$CORE/stubs/org/slf4j/NopLogger.java" <<'EOF'
package org.slf4j; final class NopLogger implements Logger { public boolean isTraceEnabled(){return true;} public boolean isDebugEnabled(){return true;} public boolean isInfoEnabled(){return true;} public boolean isWarnEnabled(){return true;} public boolean isErrorEnabled(){return true;} public void trace(String s){} public void trace(String s,Throwable t){} public void debug(String s){} public void debug(String s,Throwable t){} public void info(String s){} public void info(String s,Throwable t){} public void warn(String s){} public void warn(String s,Throwable t){} public void error(String s){} public void error(String s,Throwable t){} }
EOF
cat > "$CORE/stubs/org/slf4j/LoggerFactory.java" <<'EOF'
package org.slf4j; public final class LoggerFactory { private static final Logger LOGGER=new NopLogger(); public static Logger getLogger(Class<?> c){return LOGGER;} public static Logger getLogger(String s){return LOGGER;} }
EOF
cat > "$CORE/stubs/org/slf4j/MDC.java" <<'EOF'
package org.slf4j; import java.util.HashMap; import java.util.Map; public final class MDC { private static final ThreadLocal<Map<String,String>> VALUES=new ThreadLocal<Map<String,String>>(){ protected Map<String,String> initialValue(){return new HashMap<String,String>();} }; public static String get(String k){return VALUES.get().get(k);} public static void put(String k,String v){if(v==null)throw new IllegalArgumentException("null MDC value");VALUES.get().put(k,v);} public static void remove(String k){VALUES.get().remove(k);} public static void clear(){VALUES.get().clear();} public static Map<String,String> getCopyOfContextMap(){return VALUES.get().isEmpty()?null:new HashMap<String,String>(VALUES.get());} public static void setContextMap(Map<String,String> m){VALUES.set(m==null?new HashMap<String,String>():new HashMap<String,String>(m));} }
EOF
find "$ROOT/unilog-core/src/main/java" "$CORE/stubs" -name '*.java' -print0 | xargs -0 javac --release 8 -encoding UTF-8 -d "$CORE/classes"
echo "core compiled $(find "$CORE/classes/dev/flyfish/unilog" -name '*.class' | wc -l) classes"
javap -verbose "$(find "$CORE/classes/dev/flyfish/unilog" -name 'StructuredLogger.class' | head -1)" | grep 'major version' | head -1

cat > "$CORE/OfflineCoreContracts.java" <<'EOF'
import dev.flyfish.unilog.api.AccessLogEvent;
import dev.flyfish.unilog.api.LogFields;
import dev.flyfish.unilog.api.LogOutcome;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
import dev.flyfish.unilog.context.MdcScope;
import dev.flyfish.unilog.http.ClientAddressResolver;
import dev.flyfish.unilog.http.TrustedProxyClientAddressResolver;
import dev.flyfish.unilog.security.CorrelationIdentifiers;
import dev.flyfish.unilog.security.DefaultLogSanitizer;
import dev.flyfish.unilog.security.GuardedRequestIdGenerator;
import dev.flyfish.unilog.security.MdcExportPolicy;
import dev.flyfish.unilog.security.RequestIdGenerator;
import java.net.URI;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.MDC;
public final class OfflineCoreContracts {
  private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
  public static void main(String[] args){
    check(CorrelationIdentifiers.isTraceId("4bf92f3577b34da6a3ce929d0e0e4736"),"trace id");
    check(!CorrelationIdentifiers.isSpanId("0000000000000000"),"zero span id");
    RequestIdGenerator brokenGenerator=new RequestIdGenerator(){public String generate(){throw new IllegalStateException("broken");}public boolean isValid(String value){throw new IllegalStateException("broken");}};
    GuardedRequestIdGenerator guardedGenerator=new GuardedRequestIdGenerator(brokenGenerator);
    check(CorrelationIdentifiers.isRequestId(guardedGenerator.generate()),"request id fallback");
    check(!guardedGenerator.isValid("forged\nrequest"),"request id baseline");
    DefaultLogSanitizer sanitizer=new DefaultLogSanitizer();
    check("[REDACTED]".equals(sanitizer.sanitizeValue("business.api_token","secret")),"secret redaction");
    check("https://example.test/orders".equals(sanitizer.sanitizeValue("url.original",URI.create("https://u:p@example.test/orders?q=secret#x"))),"URI minimization");
    Map<String,Object> raw=new LinkedHashMap<String,Object>(); raw.put("http.response.status_code",204); raw.put("third.party.secret","leak");
    Map<String,String> selected=new MdcExportPolicy().select(raw);
    check("204".equals(selected.get("http.response.status_code"))&&!selected.containsKey("third.party.secret"),"MDC policy");
    AccessLogEvent event=AccessLogEvent.builder().method("GET").path("/health").status(200).durationNanos(10L).requestId("request-12345678").build();
    check(event.getStatus()==200,"access event");
    ClientAddressResolver resolver=new TrustedProxyClientAddressResolver(Arrays.asList("10.0.0.0/8"));
    check("198.51.100.20".equals(resolver.resolve("10.0.0.5",null,"198.51.100.20")),"trusted proxy");
    MDC.put("request.id","before"); Map<String,String> overlay=new LinkedHashMap<String,String>(); overlay.put("request.id","inside"); overlay.put("business.order.id","O-1");
    try(MdcScope ignored=MdcScope.open(overlay)){check("inside".equals(MDC.get("request.id")),"MDC install");}
    check("before".equals(MDC.get("request.id"))&&MDC.get("business.order.id")==null,"MDC restore");
    new StructuredLoggerFactory().getLogger(OfflineCoreContracts.class).info("offline.contract.passed",LogOutcome.SUCCESS,LogFields.of("business.contract","core"));
    System.out.println("offline core behavior contracts passed");
  }
}
EOF
javac --release 8 -encoding UTF-8 -cp "$CORE/classes" -d "$CORE/classes" "$CORE/OfflineCoreContracts.java"
java -ea -cp "$CORE/classes" OfflineCoreContracts

compile_logback_support() {
  local tmp=/tmp/ulog-logback-support-compile
  rm -rf "$tmp"
  mkdir -p "$tmp/classes" \
    "$tmp/stubs/ch/qos/logback/classic/pattern" \
    "$tmp/stubs/ch/qos/logback/classic/spi" \
    "$tmp/stubs/ch/qos/logback/classic" \
    "$tmp/stubs/ch/qos/logback/core/encoder" \
    "$tmp/stubs/co/elastic/logging" \
    "$tmp/stubs/org/slf4j"
  cat > "$tmp/stubs/org/slf4j/Marker.java" <<'EOF'
package org.slf4j; import java.util.Iterator; public interface Marker { String getName(); Iterator<Marker> iterator(); }
EOF
  cat > "$tmp/stubs/ch/qos/logback/core/encoder/EncoderBase.java" <<'EOF'
package ch.qos.logback.core.encoder; public abstract class EncoderBase<E> { public Object getContext(){return null;} public void start(){} public void stop(){} public abstract byte[] encode(E e); public abstract byte[] headerBytes(); public abstract byte[] footerBytes(); }
EOF
  cat > "$tmp/stubs/ch/qos/logback/classic/Level.java" <<'EOF'
package ch.qos.logback.classic; public final class Level { public String toString(){return "INFO";} }
EOF
  cat > "$tmp/stubs/ch/qos/logback/classic/spi/IThrowableProxy.java" <<'EOF'
package ch.qos.logback.classic.spi; public interface IThrowableProxy { String getClassName(); String getMessage(); }
EOF
  cat > "$tmp/stubs/ch/qos/logback/classic/spi/ThrowableProxy.java" <<'EOF'
package ch.qos.logback.classic.spi; public class ThrowableProxy implements IThrowableProxy { public Throwable getThrowable(){return null;} public String getClassName(){return null;} public String getMessage(){return null;} }
EOF
  cat > "$tmp/stubs/ch/qos/logback/classic/spi/ILoggingEvent.java" <<'EOF'
package ch.qos.logback.classic.spi; import ch.qos.logback.classic.Level; import java.util.Map; import org.slf4j.Marker; public interface ILoggingEvent { long getTimeStamp(); Level getLevel(); String getFormattedMessage(); String getThreadName(); String getLoggerName(); Map<String,String> getMDCPropertyMap(); Marker getMarker(); StackTraceElement[] getCallerData(); IThrowableProxy getThrowableProxy(); }
EOF
  cat > "$tmp/stubs/ch/qos/logback/classic/pattern/ThrowableProxyConverter.java" <<'EOF'
package ch.qos.logback.classic.pattern; import ch.qos.logback.classic.spi.ILoggingEvent; public class ThrowableProxyConverter { public void setContext(Object o){} public void start(){} public void stop(){} public String convert(ILoggingEvent e){return "";} }
EOF
  cat > "$tmp/stubs/co/elastic/logging/AdditionalField.java" <<'EOF'
package co.elastic.logging; public class AdditionalField { }
EOF
  cat > "$tmp/stubs/co/elastic/logging/JsonUtils.java" <<'EOF'
package co.elastic.logging; public final class JsonUtils { public static void quoteAsString(CharSequence value,StringBuilder builder){} }
EOF
  cat > "$tmp/stubs/co/elastic/logging/EcsJsonSerializer.java" <<'EOF'
package co.elastic.logging; import java.util.List; public final class EcsJsonSerializer { public static String computeEventDataset(String d,String s){return d;} public static void serializeObjectStart(StringBuilder b,long t){} public static void serializeLogLevel(StringBuilder b,String v){} public static void serializeFormattedMessage(StringBuilder b,String v){} public static void serializeEcsVersion(StringBuilder b){} public static void serializeServiceName(StringBuilder b,String v){} public static void serializeServiceVersion(StringBuilder b,String v){} public static void serializeServiceEnvironment(StringBuilder b,String v){} public static void serializeServiceNodeName(StringBuilder b,String v){} public static void serializeEventDataset(StringBuilder b,String v){} public static void serializeThreadName(StringBuilder b,String v){} public static void serializeLoggerName(StringBuilder b,String v){} public static void serializeAdditionalFields(StringBuilder b,List<AdditionalField> v){} public static void serializeMdcEntry(StringBuilder b,String k,String v){} public static void serializeTagStart(StringBuilder b){} public static void serializeSingleTag(StringBuilder b,String v){} public static void serializeTagEnd(StringBuilder b){} public static void serializeOrigin(StringBuilder b,StackTraceElement v){} public static void serializeException(StringBuilder b,Throwable v,boolean a){} public static void serializeException(StringBuilder b,String c,CharSequence m,CharSequence s,boolean a){} public static void serializeObjectEnd(StringBuilder b){} }
EOF
  find "$ROOT/unilog-logback-support/src/main/java" "$tmp/stubs" -name '*.java' -print0 | \
    xargs -0 javac --release 8 -encoding UTF-8 -cp "$CORE/classes" -d "$tmp/classes"
  echo "logback support compiled $(find "$tmp/classes/dev/flyfish/unilog" -name '*.class' | wc -l) classes"
  javap -verbose "$(find "$tmp/classes/dev/flyfish/unilog" -name 'UniLogEcsEncoder.class' | head -1)" | grep 'major version' | head -1
}

compile_log4j2_support() {
  local tmp=/tmp/ulog-log4j2-support-compile
  rm -rf "$tmp"
  mkdir -p "$tmp/classes" \
    "$tmp/stubs/co/elastic/logging/log4j2" \
    "$tmp/stubs/co/elastic/logging" \
    "$tmp/stubs/org/apache/logging/log4j/core" \
    "$tmp/stubs/org/apache/logging/log4j/util"
  cat > "$tmp/stubs/co/elastic/logging/EcsJsonSerializer.java" <<'EOF'
package co.elastic.logging; public final class EcsJsonSerializer { public static void serializeMdcEntry(StringBuilder b,String k,String v){} }
EOF
  cat > "$tmp/stubs/co/elastic/logging/JsonUtils.java" <<'EOF'
package co.elastic.logging; public final class JsonUtils { public static void quoteAsString(CharSequence value,StringBuilder builder){} }
EOF
  cat > "$tmp/stubs/co/elastic/logging/log4j2/MdcSerializer.java" <<'EOF'
package co.elastic.logging.log4j2; import org.apache.logging.log4j.core.LogEvent; public interface MdcSerializer { void serializeMdc(LogEvent event,StringBuilder builder); }
EOF
  cat > "$tmp/stubs/org/apache/logging/log4j/util/ReadOnlyStringMap.java" <<'EOF'
package org.apache.logging.log4j.util; import java.util.Map; public interface ReadOnlyStringMap { Map<String,String> toMap(); }
EOF
  cat > "$tmp/stubs/org/apache/logging/log4j/core/LogEvent.java" <<'EOF'
package org.apache.logging.log4j.core; import org.apache.logging.log4j.util.ReadOnlyStringMap; public interface LogEvent { ReadOnlyStringMap getContextData(); }
EOF
  find "$ROOT/unilog-log4j2-support/src/main/java" "$tmp/stubs" -name '*.java' -print0 | \
    xargs -0 javac --release 8 -encoding UTF-8 -cp "$CORE/classes" -d "$tmp/classes"
  echo "log4j2 support compiled $(find "$tmp/classes/dev/flyfish/unilog" -name '*.class' | wc -l) classes"
  javap -verbose "$(find "$tmp/classes/dev/flyfish/unilog" -name 'UniLogMdcSerializer.class' | head -1)" | grep 'major version' | head -1
}

compile_logback_support
compile_log4j2_support

compile_line() {
  local line=$1 servlet=$2 release=$3
  local tmp=/tmp/ulog-${line}-compile
  rm -rf "$tmp" && mkdir -p "$tmp/stubs" "$tmp/classes"
  local S="$tmp/stubs"
  mkdir -p "$S/org/springframework/boot/autoconfigure/condition" "$S/org/springframework/boot/autoconfigure" \
    "$S/org/springframework/boot/context/properties" "$S/org/springframework/boot/env" "$S/org/springframework/boot/web/servlet" \
    "$S/org/springframework/context/annotation" "$S/org/springframework/core/env" "$S/org/springframework/core" \
    "$S/org/springframework/util" "$S/org/springframework/web/filter" "$S/org/springframework/web/servlet" \
    "$S/org/springframework/boot" "$S/$servlet/http" "$S/$servlet"
  cat > "$S/org/springframework/boot/SpringApplication.java" <<'EOF'
package org.springframework.boot; public class SpringApplication { public ClassLoader getClassLoader(){ return null; } }
EOF
  cat > "$S/org/springframework/boot/env/EnvironmentPostProcessor.java" <<'EOF'
package org.springframework.boot.env; import org.springframework.boot.SpringApplication; import org.springframework.core.env.ConfigurableEnvironment; public interface EnvironmentPostProcessor { void postProcessEnvironment(ConfigurableEnvironment e, SpringApplication a); }
EOF
  cat > "$S/org/springframework/core/Ordered.java" <<'EOF'
package org.springframework.core; public interface Ordered { int HIGHEST_PRECEDENCE=Integer.MIN_VALUE; int getOrder(); }
EOF
  cat > "$S/org/springframework/core/env/MapPropertySource.java" <<'EOF'
package org.springframework.core.env; import java.util.Map; public class MapPropertySource { public MapPropertySource(String n, Map<String,Object> v){} }
EOF
  cat > "$S/org/springframework/core/env/MutablePropertySources.java" <<'EOF'
package org.springframework.core.env; public class MutablePropertySources { public void addFirst(MapPropertySource s){} }
EOF
  cat > "$S/org/springframework/core/env/ConfigurableEnvironment.java" <<'EOF'
package org.springframework.core.env; public interface ConfigurableEnvironment { String getProperty(String k); String[] getActiveProfiles(); MutablePropertySources getPropertySources(); }
EOF
  cat > "$S/org/springframework/util/StringUtils.java" <<'EOF'
package org.springframework.util; public final class StringUtils { public static boolean hasText(String s){ return s!=null&&!s.trim().isEmpty(); } }
EOF
  cat > "$S/org/springframework/util/AntPathMatcher.java" <<'EOF'
package org.springframework.util; public class AntPathMatcher { public boolean match(String p,String s){return false;} }
EOF
  cat > "$S/org/springframework/context/annotation/Bean.java" <<'EOF'
package org.springframework.context.annotation; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD) public @interface Bean { String[] name() default {}; }
EOF
  cat > "$S/org/springframework/context/annotation/Configuration.java" <<'EOF'
package org.springframework.context.annotation; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface Configuration { boolean proxyBeanMethods() default true; }
EOF
  cat > "$S/org/springframework/boot/context/properties/ConfigurationProperties.java" <<'EOF'
package org.springframework.boot.context.properties; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface ConfigurationProperties { String prefix(); }
EOF
  cat > "$S/org/springframework/boot/context/properties/EnableConfigurationProperties.java" <<'EOF'
package org.springframework.boot.context.properties; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface EnableConfigurationProperties { Class<?>[] value() default {}; }
EOF
  cat > "$S/org/springframework/boot/autoconfigure/AutoConfigureAfter.java" <<'EOF'
package org.springframework.boot.autoconfigure; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface AutoConfigureAfter { Class<?>[] value() default {}; String[] name() default {}; }
EOF
  cat > "$S/org/springframework/boot/autoconfigure/AutoConfiguration.java" <<'EOF'
package org.springframework.boot.autoconfigure; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface AutoConfiguration { Class<?>[] before() default {}; Class<?>[] after() default {}; String[] beforeName() default {}; String[] afterName() default {}; }
EOF
  cat > "$S/org/springframework/boot/autoconfigure/condition/ConditionalOnMissingBean.java" <<'EOF'
package org.springframework.boot.autoconfigure.condition; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target({ElementType.TYPE,ElementType.METHOD}) public @interface ConditionalOnMissingBean { Class<?>[] value() default {}; String[] name() default {}; }
EOF
  cat > "$S/org/springframework/boot/autoconfigure/condition/ConditionalOnBean.java" <<'EOF'
package org.springframework.boot.autoconfigure.condition; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target({ElementType.TYPE,ElementType.METHOD}) public @interface ConditionalOnBean { Class<?>[] value() default {}; String[] name() default {}; }
EOF
  cat > "$S/org/springframework/boot/autoconfigure/condition/ConditionalOnClass.java" <<'EOF'
package org.springframework.boot.autoconfigure.condition; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target({ElementType.TYPE,ElementType.METHOD}) public @interface ConditionalOnClass { Class<?>[] value() default {}; String[] name() default {}; }
EOF
  cat > "$S/org/springframework/boot/autoconfigure/condition/ConditionalOnProperty.java" <<'EOF'
package org.springframework.boot.autoconfigure.condition; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target({ElementType.TYPE,ElementType.METHOD}) public @interface ConditionalOnProperty { String prefix() default ""; String[] name() default {}; String havingValue() default ""; boolean matchIfMissing() default false; }
EOF
  cat > "$S/org/springframework/boot/autoconfigure/condition/ConditionalOnWebApplication.java" <<'EOF'
package org.springframework.boot.autoconfigure.condition; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface ConditionalOnWebApplication { Type type() default Type.ANY; enum Type { ANY,SERVLET,REACTIVE } }
EOF
  cat > "$S/org/springframework/boot/web/servlet/FilterRegistrationBean.java" <<EOF
package org.springframework.boot.web.servlet; import java.util.EnumSet; import ${servlet//\//.}.DispatcherType; public class FilterRegistrationBean<T> { public void setName(String n){} public void setFilter(T f){} public void setOrder(int o){} public void setAsyncSupported(boolean b){} public void setDispatcherTypes(EnumSet<DispatcherType> d){} public void addUrlPatterns(String... p){} }
EOF
  cat > "$S/org/springframework/web/servlet/HandlerMapping.java" <<'EOF'
package org.springframework.web.servlet; public interface HandlerMapping { String BEST_MATCHING_PATTERN_ATTRIBUTE="bestMatchingPattern"; }
EOF
  cat > "$S/$servlet/ServletException.java" <<EOF
package ${servlet//\//.}; public class ServletException extends Exception { public ServletException(){} public ServletException(String s){super(s);} }
EOF
  cat > "$S/$servlet/DispatcherType.java" <<EOF
package ${servlet//\//.}; public enum DispatcherType { REQUEST,ASYNC,ERROR,FORWARD,INCLUDE }
EOF
  cat > "$S/$servlet/FilterChain.java" <<EOF
package ${servlet//\//.}; import java.io.IOException; import ${servlet//\//.}.http.HttpServletRequest; import ${servlet//\//.}.http.HttpServletResponse; public interface FilterChain { void doFilter(HttpServletRequest r,HttpServletResponse s) throws IOException,ServletException; }
EOF
  cat > "$S/$servlet/AsyncListener.java" <<EOF
package ${servlet//\//.}; import java.io.IOException; public interface AsyncListener { void onComplete(AsyncEvent e) throws IOException; void onTimeout(AsyncEvent e) throws IOException; void onError(AsyncEvent e) throws IOException; void onStartAsync(AsyncEvent e) throws IOException; }
EOF
  cat > "$S/$servlet/AsyncContext.java" <<EOF
package ${servlet//\//.}; public interface AsyncContext { void addListener(AsyncListener l); }
EOF
  cat > "$S/$servlet/AsyncEvent.java" <<EOF
package ${servlet//\//.}; public class AsyncEvent { public AsyncContext getAsyncContext(){return null;} }
EOF
  cat > "$S/$servlet/http/HttpServletRequest.java" <<EOF
package ${servlet//\//.}.http; import ${servlet//\//.}.AsyncContext; import java.security.Principal; public interface HttpServletRequest { String getRequestURI(); String getHeader(String n); String getRemoteAddr(); String getProtocol(); String getMethod(); Principal getUserPrincipal(); Object getAttribute(String n); void setAttribute(String n,Object v); boolean isAsyncStarted(); AsyncContext getAsyncContext(); }
EOF
  cat > "$S/$servlet/http/HttpServletResponse.java" <<EOF
package ${servlet//\//.}.http; public interface HttpServletResponse { void setHeader(String n,String v); int getStatus(); }
EOF
  cat > "$S/org/springframework/web/filter/OncePerRequestFilter.java" <<EOF
package org.springframework.web.filter; import java.io.IOException; import ${servlet//\//.}.FilterChain; import ${servlet//\//.}.ServletException; import ${servlet//\//.}.http.HttpServletRequest; import ${servlet//\//.}.http.HttpServletResponse; public abstract class OncePerRequestFilter { protected boolean shouldNotFilter(HttpServletRequest r) throws ServletException {return false;} protected boolean shouldNotFilterAsyncDispatch(){return false;} protected boolean shouldNotFilterErrorDispatch(){return false;} protected abstract void doFilterInternal(HttpServletRequest r,HttpServletResponse s,FilterChain c) throws ServletException,IOException; }
EOF
  local module="$ROOT/unilog-${line}-autoconfigure/src/main/java"
  find "$module" "$S" -name '*.java' -print0 | xargs -0 javac --release "$release" -encoding UTF-8 -cp "$CORE/classes" -d "$tmp/classes"
  echo "$line compiled $(find "$tmp/classes/dev/flyfish/unilog" -name '*.class' | wc -l) classes"
  javap -verbose "$(find "$tmp/classes/dev/flyfish/unilog" -name 'UniLogAccessFilter.class' | head -1)" | grep 'major version' | head -1
}
compile_line spring-boot2 javax/servlet 8
compile_line spring-boot3 jakarta/servlet 17
