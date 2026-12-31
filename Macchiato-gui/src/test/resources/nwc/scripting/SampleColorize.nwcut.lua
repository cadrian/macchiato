-- Sample standalone NWC user tool: give every selected object a highlight color.

local score = nwcut.loadFile()
local function colorize(item)
  if item:IsFake() then
    return
  end
  if (item:GetNum('Color') or 0) == 0 then
    item:Set('Color', 2)
  end
end
score:forSelection(colorize):save()
