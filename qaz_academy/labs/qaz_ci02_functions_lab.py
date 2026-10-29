"""CI-02 lab: pure function core and injected formatting dependency."""
def subtotal(prices, tax_rate):
    if tax_rate < 0:
        raise ValueError("tax rate must be non-negative")
    if any(price < 0 for price in prices):
        raise ValueError("prices must be non-negative")
    return sum(prices) * (1 + tax_rate)

def build_receipt(prices, tax_rate, formatter):
    total = subtotal(prices, tax_rate)
    return formatter(total)

if __name__ == "__main__":
    print(build_receipt([10, 5], 0.1, lambda total: f"total={total:.2f}"))
