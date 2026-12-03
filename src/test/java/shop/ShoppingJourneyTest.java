package shop;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.junit.jupiter.api.Assertions.*;
import java.math.*;
import java.nio.file.*;
import java.util.*;
import com.microsoft.playwright.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ShoppingJourneyTest {
    static final String PACK = "sauce-labs-backpack";
    static final String LIGHT = "sauce-labs-bike-light";
    static final String PACK_NAME = "Sauce Labs Backpack";
    static final String LIGHT_NAME = "Sauce Labs Bike Light";
    Storefront shop;
    Playwright playwright;
    Browser browser;
    BrowserContext context;
    @BeforeAll void launch() {
        playwright = Playwright.create();
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
            .setHeadless(!Boolean.getBoolean("headed"));
        browser = switch (System.getProperty("browser", "chromium")) {
            case "chrome" -> playwright.chromium().launch(options.setChannel("chrome"));
            case "chromium" -> playwright.chromium().launch(options);
            case "firefox" -> playwright.firefox().launch(options);
            default -> throw new IllegalArgumentException("Unknown browser");
        };
    }
    @BeforeEach void open() {
        context = browser.newContext(new Browser.NewContextOptions().setViewportSize(1100, 800));
        shop = new Storefront(context.newPage());
        shop.page.navigate("https://www.saucedemo.com/");
    }
    @AfterEach void closeContext() { if (context != null) context.close(); }
    @AfterAll void shutdown() { if (playwright != null) playwright.close(); }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "locked_out_user|secret_sauce|Sorry, this user has been locked out.",
        "standard_user|incorrect|Username and password do not match any user in this service"})
    void rejectedLogin(String user, String password, String reason) {
        shop.login(user, password);
        shop.expect("error", "Epic sadface: " + reason);
    }

    @ParameterizedTest
    @ValueSource(strings = {"az", "za", "lohi", "hilo"})
    void catalogueSortPreservesAllProducts(String order) {
        shop.enterStore();
        boolean price = order.equals("lohi") || order.equals("hilo");
        String field = price ? "inventory-item-price" : "inventory-item-name";
        var expected = new ArrayList<>(shop.values(field));
        assertTrue(expected.size() > 1);
        Comparator<String> comparator = price ? Comparator.comparing(Storefront::dollars) : Comparator.naturalOrder();
        expected.sort(order.equals("za") || order.equals("hilo") ? comparator.reversed() : comparator);
        shop.sort(order);
        assertEquals(expected, shop.values(field));
    }

    @Test void cartSurvivesRefreshAndSupportsRemoval() {
        shop.enterStore();
        shop.add(PACK);
        shop.add(LIGHT);
        shop.expect("shopping-cart-badge", "2");
        shop.cart();
        shop.refresh();
        assertEquals(Set.of(PACK_NAME, LIGHT_NAME), new HashSet<>(shop.values("inventory-item-name")));
        shop.click("remove-" + PACK);
        shop.expect("shopping-cart-badge", "1");
        assertEquals(List.of(LIGHT_NAME), shop.values("inventory-item-name"));
        shop.click("continue-shopping");
        shop.expect("title", "Products");
    }

    @ParameterizedTest
    @CsvSource({"'',Rahman,1212,First Name", "Nadia,'',1212,Last Name", "Nadia,Rahman,'',Postal Code"})
    void checkoutRequiresCustomerDetails(String first, String last, String zip, String missing) {
        shop.enterStore();
        shop.add(LIGHT);
        shop.cart();
        shop.checkout();
        shop.customer(first, last, zip);
        shop.expect("error", "Error: " + missing + " is required");
        shop.expect("title", "Checkout: Your Information");
    }

    @Test void cancellingReviewKeepsBasket() {
        shop.enterStore();
        shop.add(PACK);
        shop.cart();
        shop.checkout();
        shop.customer("Nadia", "Rahman", "1212");
        shop.expect("title", "Checkout: Overview");
        shop.click("cancel");
        shop.expect("title", "Products");
        shop.cart();
        assertEquals(List.of(PACK_NAME), shop.values("inventory-item-name"));
    }

    @Test void completesTwoItemOrderAtVerifiedTotal() throws Exception {
        shop.enterStore();
        shop.add(PACK);
        shop.add(LIGHT);
        shop.cart();
        var prices = shop.values("inventory-item-price");
        assertEquals(2, prices.size());
        BigDecimal subtotal = prices.stream().map(Storefront::dollars).reduce(BigDecimal.ZERO, BigDecimal::add);
        shop.checkout();
        shop.customer("Nadia", "Rahman", "1212");
        shop.expect("title", "Checkout: Overview");
        assertEquals(Set.of(PACK_NAME, LIGHT_NAME), new HashSet<>(shop.values("inventory-item-name")));
        BigDecimal tax = subtotal.multiply(new BigDecimal("0.08")).setScale(2, RoundingMode.HALF_UP);
        assertEquals(subtotal, Storefront.dollars(shop.text("subtotal-label")));
        assertEquals(tax, Storefront.dollars(shop.text("tax-label")));
        assertEquals(subtotal.add(tax), Storefront.dollars(shop.text("total-label")));
        Path evidence = Files.createDirectories(Path.of("target", "evidence"));
        shop.page.screenshot(new Page.ScreenshotOptions().setPath(evidence.resolve("review.png")).setFullPage(true));
        shop.click("finish");
        shop.expect("complete-header", "Thank you for your order!");
        shop.click("back-to-products");
        shop.cart();
        assertTrue(shop.values("inventory-item-name").isEmpty());
    }

    @Test void narrowViewportAllowsProductDetailPurchase() {
        shop.page.setViewportSize(390, 844);
        shop.enterStore();
        shop.page.getByText(PACK_NAME, new Page.GetByTextOptions().setExact(true)).click();
        shop.expect("inventory-item-name", PACK_NAME);
        shop.click("add-to-cart");
        shop.cart();
        assertEquals(List.of(PACK_NAME), shop.values("inventory-item-name"));
    }

}
