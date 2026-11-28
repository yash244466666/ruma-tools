import { expect, it } from "vitest"
import { cmPerUnit, formatMeasure } from "./units"

it("converts the same foot as length, area, and volume", () => {
  expect(formatMeasure(30.48, "in")).toBe("12 in")
  expect(formatMeasure(30.48 ** 2, "ft", 2)).toBe("1 ft²")
  expect(formatMeasure(30.48 ** 3, "in", 3)).toBe("1,728 in³")
  expect(cmPerUnit("yd")).toBeCloseTo(91.44)
  expect(cmPerUnit("mm")).toBe(0.1)
})
