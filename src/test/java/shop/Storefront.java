package shop;

import java.math.BigDecimal;
import java.util.List;
import com.microsoft.playwright.*;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Browser actions for the public Swag Labs customer journey. */
final class Storefront {
    final Page page;
    Storefront(Page page) { this.page = page; }
    private Locator field(String id) { return page.locator("[data-test='" + id + "']"); }
    void click(String id) { field(id).click(); }
    void type(String id, String value) { field(id).fill(value); }
    String text(String id) { return field(id).first().innerText(); }
    List<String> values(String id) { return field(id).allTextContents(); }
    void expect(String id, String text) { assertThat(field(id)).hasText(text); }
    void sort(String order) { field("product-sort-container").selectOption(order); }
    void refresh() { page.reload(); }

    void login(String user, String password) {
        type("username", user);
        type("password", password);
        click("login-button");
    }
    void enterStore() {
        login("standard_user", "secret_sauce");
        expect("title", "Products");
    }
    void add(String product) { click("add-to-cart-" + product); }
    void cart() {
        click("shopping-cart-link");
        expect("title", "Your Cart");
    }
    void checkout() {
        click("checkout");
        expect("title", "Checkout: Your Information");
    }
    void customer(String first, String last, String zip) {
        type("firstName", first);
        type("lastName", last);
        type("postalCode", zip);
        click("continue");
    }
    static BigDecimal dollars(String label) {
        return new BigDecimal(label.substring(label.lastIndexOf('$') + 1).trim());
    }
}
