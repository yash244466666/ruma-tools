import { useState } from "react"
import { cmPerUnit, measureUnits, type LengthUnit } from "./units"

export function UnitPicker({
  unit,
  onChange,
}: {
  unit: LengthUnit
  onChange: (unit: LengthUnit) => void
}) {
  return (
    <label className="grid gap-1 text-sm font-semibold">
      Measurement unit
      <select
        className="app-input"
        value={unit}
        onChange={(event) => onChange(event.target.value as LengthUnit)}
      >
        {measureUnits.map((entry) => (
          <option key={entry.symbol} value={entry.symbol}>
            {entry.label} ({entry.symbol})
          </option>
        ))}
      </select>
    </label>
  )
}

// Retain the number as typed with its input unit. Switching display units is lossless.
export function useLengthInput(initialCm: number | undefined, unit: LengthUnit) {
  const [input, setInput] = useState<{ text: string; unit: LengthUnit }>(() => ({
    text: initialCm?.toString() ?? "",
    unit: "cm",
  }))
  const cm = input.text.trim() === "" ? NaN : Number(input.text) * cmPerUnit(input.unit)
  const text =
    input.unit === unit
      ? input.text
      : Number.isFinite(cm)
        ? String(Number((cm / cmPerUnit(unit)).toPrecision(12)))
        : ""
  return { cm, text, setText: (value: string) => setInput({ text: value, unit }) }
}
