-- Atomic sliding-window-log rate limiter backed by a sorted set.
-- KEYS[1] = window key (a Redis ZSET; member = unique id, score = timestamp)
-- ARGV[1] = windowMillis   (length of the sliding window)
-- ARGV[2] = limit          (max requests per window)
-- ARGV[3] = nowMillis      (caller's clock)
-- ARGV[4] = requested      (permits to consume)
-- ARGV[5] = memberId       (unique per request, so entries never collide)
-- Returns: { allowed(0|1), remaining, retryAfterMillis }
--
-- Evict-count-append is one atomic script, so the count can never overshoot
-- the limit even under concurrent callers on different app instances.

local key       = KEYS[1]
local window    = tonumber(ARGV[1])
local limit     = tonumber(ARGV[2])
local now       = tonumber(ARGV[3])
local requested = tonumber(ARGV[4])
local member    = ARGV[5]

-- Drop timestamps that have aged out of the window.
redis.call('ZREMRANGEBYSCORE', key, 0, now - window)
local count = redis.call('ZCARD', key)

local allowed = 0
if count + requested <= limit then
  allowed = 1
  for i = 1, requested do
    redis.call('ZADD', key, now, member .. '-' .. i)
  end
  count = count + requested
end

redis.call('PEXPIRE', key, window)

local remaining = limit - count
if remaining < 0 then remaining = 0 end

local retryAfter = 0
if allowed == 0 then
  local oldest = redis.call('ZRANGE', key, 0, 0, 'WITHSCORES')
  if oldest[2] then
    retryAfter = (tonumber(oldest[2]) + window) - now
    if retryAfter < 0 then retryAfter = 0 end
  end
end

return { allowed, remaining, retryAfter }
