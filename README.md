# E-commerce Checkout Automation with Playwright

This suite follows a shopper from sign-in through checkout on [Swag Labs](https://www.saucedemo.com/), a demo e-commerce store used for browser automation. It uses the site's published demo accounts and synthetic checkout details. Each case starts with an empty basket in a fresh browser context.

## Run locally

Install JDK 17 or later and Maven 3.9+. Run the commands from this repository. Internet access is required for the storefront and first-time dependencies.

```sh
mvn test-compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.classpathScope=test" "-Dexec.args=install chromium firefox"
mvn test
mvn test "-Dbrowser=firefox"
```
The default browser is bundled Chromium. Select `-Dbrowser=chrome` to use locally installed Google Chrome.

To watch a single purchase, including the order summary:
```sh
mvn test "-Dbrowser=chrome" "-Dheaded=true" "-Dtest=ShoppingJourneyTest#completesTwoItemOrderAtVerifiedTotal"
```

## Coverage and acceptance criteria

| Area | Cases | What must hold |
|---|---:|---|
| Sign-in rejection | 2 | Locked account and incorrect password show their distinct rejection messages |
| Inventory sorting | 4 | A–Z, Z–A and both price orders match an independently sorted snapshot of the original inventory |
| Basket edits | 1 | Both selected products survive refresh. Removing one updates the badge and the remaining list |
| Customer information | 3 | Omitting first name, last name or postal code shows the corresponding message and blocks progression |
| Cancel checkout | 1 | Leaving order review returns to inventory and preserves the basket |
| Complete checkout | 1 | Both items reach review, item prices sum to the subtotal, tax rounds to cents at 8%, the total balances, confirmation appears and the basket clears |
| Narrow viewport | 1 | At 390 × 844, a buyer can open an item and add the correct product to the basket |

## Structure and evidence

`src/test/java/shop/Storefront.java` holds selectors and customer actions. `ShoppingJourneyTest.java` defines the expectations. Playwright locator assertions retry while the UI updates. The browser process is shared and test contexts are isolated.

JUnit writes case results to `target/surefire-reports/`. The purchase test captures `target/evidence/review.png` after the price checks and before placing the demo order. The GitHub Actions workflow runs Chromium and Firefox on pushes and pull requests.

When investigating a failure, record the test name and parameter, browser version, expected value, observed value and relevant screenshot or assertion. If the public site is unavailable, record the navigation error separately from an application defect. Payment processing and backend fulfilment are outside the demo site's checkout flow.

## Recorded Chrome run

[Case-by-case results](evidence/run.txt) · [Checkout screenshot](evidence/review.png)

![Two-item order after the price checks](evidence/review.png)

[Watch the recorded checkout journey](evidence/checkout.webm).
