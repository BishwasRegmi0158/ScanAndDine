-- KEYS[1] = the rate limit key
-- ARGV[1] = window size in seconds
local current = redis.call("INCR", KEYS[1])
if current == 1 then
    redis.call("EXPIRE", KEYS[1], ARGV[1])
end
return current