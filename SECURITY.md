# Security and privacy

OzonClean is a local content script, restricted by its manifest to HTTPS pages on ozon.ru and its subdomains. It has no background service worker, analytics, external scripts or network requests of its own. It does not persist data, access credentials, click controls or submit reviews.

The content script has access to the page DOM on these hosts. It checks the card heading and structure and marks matching containers for CSS hiding. If unrelated elements disappear, disable the extension and reload the page.

Use private vulnerability reporting if available, or open a GitHub issue with a non-sensitive description. Never post account identifiers, cookies, authorization headers, order numbers, addresses or private screenshots.

OzonClean is independent and not affiliated with Ozon.
