-- Version 1.0
-- End-to-end sample NWC Object Plugin: draws a small badge with an underline.

local userObjTypeName = ...

local spec = {
  { id = 'Label', label = 'Label', type = 'text', default = 'Badge' },
  { id = 'Size', label = 'Size', type = 'int', default = 2, min = 1, max = 8 },
}

local function draw(t)
  nwcdraw.setFontClass('StaffBold')
  local w = nwcdraw.calcTextSize(t.Label)
  if not nwcdraw.isDrawing() then
    return w
  end
  nwcdraw.alignText('bottom', 'left')
  nwcdraw.moveTo(-nwcdraw.width(), 0)
  nwcdraw.setPen('solid', 100)
  nwcdraw.line(0, -t.Size, w, -t.Size)
  nwcdraw.text(t.Label)
  nwcdraw.moveTo(0, 0)
end

return {
  spec = spec,
  create = function(t)
    if t.Label == nil or t.Label == '' then t.Label = 'Badge' end
  end,
  spin = function(t, direction)
    t.Size = t.Size + direction
  end,
  width = draw,
  draw = draw,
}
