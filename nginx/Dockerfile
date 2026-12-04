FROM debian:bookworm-slim AS build

ARG NGINX_VERSION=1.26.2
ARG RTMP_VERSION=1.2.2

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        build-essential ca-certificates wget libpcre3-dev libssl-dev zlib1g-dev \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /tmp/build
RUN wget -q https://nginx.org/download/nginx-${NGINX_VERSION}.tar.gz \
    && tar xzf nginx-${NGINX_VERSION}.tar.gz \
    && wget -q -O rtmp.tar.gz https://github.com/arut/nginx-rtmp-module/archive/v${RTMP_VERSION}.tar.gz \
    && tar xzf rtmp.tar.gz

WORKDIR /tmp/build/nginx-${NGINX_VERSION}
RUN ./configure \
        --sbin-path=/usr/local/sbin/nginx \
        --conf-path=/etc/nginx/nginx.conf \
        --error-log-path=/var/log/nginx/error.log \
        --http-log-path=/var/log/nginx/access.log \
        --pid-path=/var/run/nginx/nginx.pid \
        --lock-path=/var/lock/nginx/nginx.lock \
        --http-client-body-temp-path=/tmp/nginx-client-body \
        --http-proxy-temp-path=/tmp/nginx-proxy \
        --http-fastcgi-temp-path=/tmp/nginx-fastcgi \
        --http-uwsgi-temp-path=/tmp/nginx-uwsgi \
        --http-scgi-temp-path=/tmp/nginx-scgi \
        --with-http_ssl_module \
        --with-http_auth_request_module \
        --with-threads \
        --with-cc-opt=-Wno-error \
        --add-module=/tmp/build/nginx-rtmp-module-${RTMP_VERSION} \
    && make -j"$(nproc)" \
    && make install

FROM debian:bookworm-slim

RUN apt-get update \
    && apt-get install -y --no-install-recommends libpcre3 libssl3 zlib1g ca-certificates \
    && rm -rf /var/lib/apt/lists/* \
    && mkdir -p /var/log/nginx /var/run/nginx /var/lock/nginx \
    && ln -sf /dev/stdout /var/log/nginx/access.log \
    && ln -sf /dev/stderr /var/log/nginx/error.log

COPY --from=build /usr/local/sbin/nginx /usr/local/sbin/nginx
COPY --from=build /etc/nginx /etc/nginx

EXPOSE 1935 8080

CMD ["nginx", "-g", "daemon off;"]
