import { units } from "@/tools/unit-converter/unit-data"

export const lengthSymbols = ["mm", "cm", "m", "in", "ft", "yd"] as const
export type LengthUnit = (typeof lengthSymbols)[number]
export const measureUnits = lengthSymbols.map((symbol) => {
  const definition = units.length.find((entry) => entry.symbol === symbol)!
  return { symbol, label: definition.label, cm: definition.toBase(1) * 100 }
})
export const defaultUnit: LengthUnit = "cm"
export function cmPerUnit(unit: LengthUnit) {
  return measureUnits.find((definition) => definition.symbol === unit)!.cm
}
const measurementFormat = new Intl.NumberFormat(undefined, { maximumSignificantDigits: 5 })
export function formatMeasure(cmValue: number, unit: LengthUnit, power: 1 | 2 | 3 = 1) {
  const suffix = power === 1 ? "" : power === 2 ? "²" : "³"
  return measurementFormat.format(cmValue / cmPerUnit(unit) ** power) + " " + unit + suffix
}
export function formatLitres(litres: number) {
  return measurementFormat.format(litres) + " L"
}
