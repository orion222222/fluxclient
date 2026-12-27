FROM nginxinc/nginx-unprivileged:1.27-alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf

# the shell plus the assets it links to; fonts keep their directory
COPY index.html app.js app.css fonts.css fmhy.json xmas-scene.webp xmas-mark.webp /usr/share/nginx/html/
COPY fonts/ /usr/share/nginx/html/fonts/

EXPOSE 8080
