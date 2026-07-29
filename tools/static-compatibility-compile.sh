#!/usr/bin/env bash
set -euo pipefail
if ! javac --help 2>&1 | grep -q -- --release; then echo "JDK 17+ javac is required for offline compatibility compilation" >&2; exit 2; fi
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
CORE=/tmp/ulog-core-compile
rm -rf "$CORE" && mkdir -p "$CORE/stubs/org/slf4j" "$CORE/classes"
cat > "$CORE/stubs/org/slf4j/Logger.java" <<'EOF'
package org.slf4j; public interface Logger { boolean isTraceEnabled(); boolean isDebugEnabled(); boolean isInfoEnabled(); boolean isWarnEnabled(); boolean isErrorEnabled(); void trace(String s); void trace(String s,Throwable t); void debug(String s); void debug(String s,Throwable t); void info(String s); void info(String s,Throwable t); void warn(String s); void warn(String s,Throwable t); void error(String s); void error(String s,Throwable t); }
EOF
cat > "$CORE/stubs/org/slf4j/LoggerFactory.java" <<'EOF'
package org.slf4j; public final class LoggerFactory { public static Logger getLogger(Class<?> c){return null;} public static Logger getLogger(String s){return null;} }
EOF
cat > "$CORE/stubs/org/slf4j/MDC.java" <<'EOF'
package org.slf4j; import java.util.Map; public final class MDC { public static String get(String k){return null;} public static void put(String k,String v){} public static void remove(String k){} public static void clear(){} public static Map<String,String> getCopyOfContextMap(){return null;} public static void setContextMap(Map<String,String> m){} }
EOF
find "$ROOT/unified-logging-core/src/main/java" "$CORE/stubs" -name '*.java' -print0 | xargs -0 javac --release 8 -encoding UTF-8 -d "$CORE/classes"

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
package ${servlet//\//.}.http; import ${servlet//\//.}.AsyncContext; public interface HttpServletRequest { String getRequestURI(); String getHeader(String n); String getRemoteAddr(); String getProtocol(); String getMethod(); Object getAttribute(String n); boolean isAsyncStarted(); AsyncContext getAsyncContext(); }
EOF
  cat > "$S/$servlet/http/HttpServletResponse.java" <<EOF
package ${servlet//\//.}.http; public interface HttpServletResponse { void setHeader(String n,String v); int getStatus(); }
EOF
  cat > "$S/org/springframework/web/filter/OncePerRequestFilter.java" <<EOF
package org.springframework.web.filter; import java.io.IOException; import ${servlet//\//.}.FilterChain; import ${servlet//\//.}.ServletException; import ${servlet//\//.}.http.HttpServletRequest; import ${servlet//\//.}.http.HttpServletResponse; public abstract class OncePerRequestFilter { protected boolean shouldNotFilter(HttpServletRequest r) throws ServletException {return false;} protected boolean shouldNotFilterAsyncDispatch(){return false;} protected boolean shouldNotFilterErrorDispatch(){return false;} protected abstract void doFilterInternal(HttpServletRequest r,HttpServletResponse s,FilterChain c) throws ServletException,IOException; }
EOF
  local module="$ROOT/unified-logging-${line}-autoconfigure/src/main/java"
  find "$module" "$S" -name '*.java' -print0 | xargs -0 javac --release "$release" -encoding UTF-8 -cp "$CORE/classes" -d "$tmp/classes"
  echo "$line compiled $(find "$tmp/classes/com/company/platform/logging" -name '*.class' | wc -l) classes"
  javap -verbose "$(find "$tmp/classes/com/company/platform/logging" -name 'UnifiedAccessLogFilter.class' | head -1)" | grep 'major version' | head -1
}
compile_line spring-boot2 javax/servlet 8
compile_line spring-boot3 jakarta/servlet 17
