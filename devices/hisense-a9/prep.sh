set -e
W=/work/img-v43
mkdir -p $W && cd $W && rm -f public.img public-no-ink.img own.img
cp ~/lineage-23.2/out/target/product/generic_arm64/system.img system.img
python3 ~/lineage-23.2/external/avb/avbtool.py erase_footer --image system.img

patch() {
    local out=$1; shift
    (cd /work/a9-patcher && sudo python3 patch_system_img.py "$@" $W/system.img > $W/$out.log 2>&1)
    sudo mv /work/a9-patcher/system_patched.img $out.img; sudo chown $(id -u):$(id -g) $out.img
    e2fsck -fy $out.img >/dev/null 2>&1 || true; resize2fs -M $out.img >/dev/null 2>&1
    e2fsck -fn $out.img | tail -1
}
patch public
patch public-no-ink --without-ink-apps

cp public.img own.img
cp /work/img-v42/adbkey.pub .
e2fsck -fy own.img >/dev/null 2>&1 || true; resize2fs own.img 3500M >/dev/null 2>&1
mkdir -p m; sudo mount -o loop own.img m
sudo mkdir -p m/system/product/etc/security
sudo cp adbkey.pub m/system/product/etc/security/adb_keys; sudo chmod 644 m/system/product/etc/security/adb_keys
sudo setfattr -n security.selinux -v u:object_r:adb_keys_file:s0 m/system/product/etc/security/adb_keys
sudo umount m
e2fsck -fy own.img >/dev/null 2>&1 || true; resize2fs -M own.img >/dev/null 2>&1
e2fsck -fn own.img | tail -1
for img in public public-no-ink own; do stat -c %s $img.img > $img.size; done
rm -f system.img
echo PREP_DONE
